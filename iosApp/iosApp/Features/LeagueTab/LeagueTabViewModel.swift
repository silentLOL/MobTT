import Foundation
import Observation
import Shared

/// The League tab: the League of My Player's Team, or why there is none.
@MainActor
@Observable
final class LeagueTabViewModel {
    private(set) var uiState: LeagueTabUiState = .loading
    /// Bumped by a retry; the route restarts `observe()` when it changes.
    private(set) var retryCount = 0

    @ObservationIgnored private let observeMyTeams: () -> any AsyncSequence<DataResult, Never>
    @ObservationIgnored private let refreshMyTeams: () async throws -> DataResult
    @ObservationIgnored private let refresher: PullToRefreshRunner
    @ObservationIgnored private let snackbar: SnackbarController
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screenViews: ScreenViewReporter
    @ObservationIgnored private let eventStream = EventChannel<LeagueTabEvent>()

    var events: AsyncStream<LeagueTabEvent> { eventStream.stream }

    init(
        observeMyTeams: @escaping () -> any AsyncSequence<DataResult, Never> = { KoinHelper.shared.observeMyTeams() },
        refreshMyTeams: @escaping () async throws -> DataResult = { try await KoinHelper.shared.refreshMyTeams() },
        snackbar: SnackbarController = .shared,
        analytics: any AnalyticsTracker = AppAnalytics.tracker
    ) {
        self.observeMyTeams = observeMyTeams
        self.refreshMyTeams = refreshMyTeams
        self.refresher = PullToRefreshRunner(screen: AnalyticsScreen.league, analytics: analytics, snackbar: snackbar)
        self.snackbar = snackbar
        self.analytics = analytics
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: AnalyticsScreen.league)
    }

    /// Reports the screen view, once per screen.
    func screenShown() {
        screenViews.report()
    }

    /// Follows My Teams until the calling task is cancelled or XTTV cannot answer.
    func observe() async {
        uiState = .loading
        for await result in observeMyTeams() {
            switch onEnum(of: result) {
            case .success(let success):
                let myTeams = success.value as? MyTeams
                if let myTeams, case .noConnection = onEnum(of: myTeams) {
                    reportNoConnection()
                }
                uiState = myTeams.map(Self.state(of:)) ?? .unavailable
            case .unavailable:
                uiState = .unavailable
            case .noConnection:
                uiState = .unavailable
                reportNoConnection()
            }
        }
    }

    /// A Refresh of My Player's Teams, bypassing the cache. A failed read keeps the cards as they were. Only the cards
    /// respond to a pull: loading, the error and the empty states ignore it, and the League of a single Team is its own
    /// screen with its own pull. Returns when the Refresh is over, so the native spinner ends then.
    func refresh() async {
        guard case .teams = uiState else { return }
        await refresher.run(
            onRetry: { [weak self] in Task { await self?.refresh() } },
            setRefreshing: { [weak self] refreshing in self?.setRefreshing(refreshing) },
            work: { [weak self] in await self?.readFreshData() ?? .failed }
        )
    }

    private func setRefreshing(_ refreshing: Bool) {
        guard case .teams(let cards, _) = uiState else { return }
        uiState = .teams(cards, isRefreshing: refreshing)
    }

    private func readFreshData() async -> RefreshOutcome {
        let result: DataResult
        do {
            result = try await refreshMyTeams()
        } catch {
            // Only a cancellation throws, and the Refresh did not finish.
            return .failed
        }
        if let failure = result.refreshFailure { return failure }
        guard case .success(let success) = onEnum(of: result), let fresh = success.value as? MyTeams else { return .failed }
        apply(fresh)
        return .refreshed
    }

    /// Replaces the cards, unless the tab has moved on to another state meanwhile, such as another My Player.
    private func apply(_ fresh: MyTeams) {
        guard case .teams(_, let isRefreshing) = uiState else { return }
        uiState = switch Self.state(of: fresh) {
        case .teams(let cards, _): .teams(cards, isRefreshing: isRefreshing)
        case let other: other
        }
    }

    func onAction(_ action: LeagueTabAction) {
        switch action {
        case .retryClicked:
            retryCount += 1
        case .choosePlayerClicked:
            eventStream.yield(.openChoosePlayer)
        case .myPlayerClicked(let playerId):
            eventStream.yield(.openPlayer(playerId: playerId))
        case .teamCardClicked(let leagueId, let teamId):
            analytics.detailOpened(kind: AnalyticsKind.league, id: leagueId, from: AnalyticsScreen.league)
            eventStream.yield(.openLeague(leagueId: leagueId, teamId: teamId))
        }
    }

    /// The inline "Can't load" state stays; the snackbar says why, and its Retry is the screen's own.
    private func reportNoConnection() {
        if snackbar.show(.noConnection(onRetry: { [weak self] in self?.onAction(.retryClicked) })) {
            analytics.noConnectionShown(screen: AnalyticsScreen.league)
        }
    }

    private static func state(of myTeams: MyTeams) -> LeagueTabUiState {
        switch onEnum(of: myTeams) {
        case .noMyPlayer:
            return .noMyPlayer
        case .unavailable, .noConnection:
            return .unavailable
        case .found(let found):
            let cards = found.teams.compactMap { detail in
                detail.leagueUi().map { LeagueTeamCardUi(teamId: detail.team.id, teamName: detail.team.name, league: $0) }
            }
            switch cards.count {
            case 0: return .noTeam(playerId: found.player.id, playerName: found.player.name)
            case 1: return .league(leagueId: cards[0].league.id, teamId: cards[0].teamId)
            default: return .teams(cards, isRefreshing: false)
            }
        }
    }
}
