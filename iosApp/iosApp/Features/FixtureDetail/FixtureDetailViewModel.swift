import Foundation
import Observation
import Shared

@MainActor
@Observable
final class FixtureDetailViewModel {
    private(set) var uiState: FixtureDetailUiState = .loading

    private let fixtureId: String
    private var loadTask: Task<Void, Never>?
    @ObservationIgnored private let eventStream = EventChannel<FixtureDetailEvent>()

    var events: AsyncStream<FixtureDetailEvent> { eventStream.stream }

    private let loadDetail: (String) async throws -> DataResult
    private let refreshDetail: (String) async throws -> DataResult
    @ObservationIgnored private let refresher: PullToRefreshRunner
    @ObservationIgnored private let sharingEnabled: Bool
    @ObservationIgnored private let linkTo: (String) -> String?
    @ObservationIgnored private let snackbar: SnackbarController
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screenViews: ScreenViewReporter

    init(
        fixtureId: String,
        loadDetail: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.loadFixtureDetail(fixtureId: $0) },
        refreshDetail: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.refreshFixtureDetail(fixtureId: $0) },
        sharingEnabled: Bool = KoinHelper.shared.isFixtureSharingEnabled(),
        linkTo: @escaping (String) -> String? = { KoinHelper.shared.fixtureLink(fixtureId: $0) },
        snackbar: SnackbarController = .shared,
        analytics: any AnalyticsTracker = AppAnalytics.tracker
    ) {
        self.fixtureId = fixtureId
        self.loadDetail = loadDetail
        self.refreshDetail = refreshDetail
        self.sharingEnabled = sharingEnabled
        self.linkTo = linkTo
        self.snackbar = snackbar
        self.analytics = analytics
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: AnalyticsScreen.fixtureDetail)
        self.refresher = PullToRefreshRunner(screen: AnalyticsScreen.fixtureDetail, analytics: analytics, snackbar: snackbar)
    }

    /// Reports the screen view, once per screen.
    func screenShown() {
        screenViews.report()
    }

    /// Starts the first load once. It runs outside the view's task, so leaving and returning to the screen neither reloads nor strands it on `.loading`.
    func loadIfNeeded() {
        guard loadTask == nil else { return }
        loadTask = Task { await load() }
    }

    func onAction(_ action: FixtureDetailAction) {
        switch action {
        case .retryClicked:
            loadTask?.cancel()
            loadTask = Task { await load() }
        case .teamClicked(let teamId):
            analytics.detailOpened(kind: AnalyticsKind.team, id: teamId, from: AnalyticsScreen.fixtureDetail)
            eventStream.yield(.openTeam(teamId: teamId))
        case .shareClicked:
            share()
        case .venueClicked:
            openVenue()
        }
    }

    /// A Refresh of the Fixture and its Matches, bypassing the cache. A failed read keeps everything as it was. Loading
    /// and the error state ignore a pull, and so does a Refresh that is already running. Returns when the Refresh is
    /// over, so the native spinner ends then.
    func refresh() async {
        guard case .content = uiState else { return }
        await refresher.run(
            onRetry: { [weak self] in Task { await self?.refresh() } },
            setRefreshing: { [weak self] refreshing in self?.setRefreshing(refreshing) },
            work: { [weak self] in await self?.readFreshData() ?? .failed }
        )
    }

    private func setRefreshing(_ refreshing: Bool) {
        guard case .content(var detail) = uiState else { return }
        detail.isRefreshing = refreshing
        uiState = .content(detail)
    }

    private func readFreshData() async -> RefreshOutcome {
        let result: DataResult
        do {
            result = try await refreshDetail(fixtureId)
        } catch {
            // Only cancellation can throw, and the Refresh is lost with it.
            return .failed
        }
        if let failure = result.refreshFailure { return failure }
        guard case .success(let success) = onEnum(of: result), let fresh = success.value as? FixtureDetail else { return .failed }
        guard case .content(let current) = uiState else { return .refreshed }
        var next = fresh.toUi(canShare: sharingEnabled)
        next.isRefreshing = current.isRefreshing
        uiState = .content(next)
        return .refreshed
    }

    private func openVenue() {
        guard case .content(let detail) = uiState, let searchText = detail.venueSearchText else { return }
        analytics.fixtureVenueTapped(status: detail.analyticsStatus)
        eventStream.yield(.openVenue(searchText: searchText))
    }

    private func share() {
        guard case .content(let detail) = uiState else { return }
        analytics.fixtureShareTapped(status: detail.analyticsStatus)
        eventStream.yield(.share(detail: detail, link: linkTo(fixtureId)))
    }

    /// The inline error stays; the snackbar says why, and its Retry is the screen's own.
    private func reportNoConnection() {
        if snackbar.show(.noConnection(onRetry: { [weak self] in self?.onAction(.retryClicked) })) {
            analytics.noConnectionShown(screen: AnalyticsScreen.fixtureDetail)
        }
    }

    private func load() async {
        uiState = .loading
        do {
            let result = try await loadDetail(fixtureId)
            guard !Task.isCancelled else { return }
            switch onEnum(of: result) {
            case .success(let success): uiState = (success.value as? FixtureDetail).map { .content($0.toUi(canShare: sharingEnabled)) } ?? .error
            case .unavailable: uiState = .error
            case .noConnection:
                uiState = .error
                reportNoConnection()
            }
        } catch {
            // Only cancellation can throw now, and the load that replaced this one owns the state.
        }
    }
}

private extension FixtureDetailUi {
    var analyticsStatus: String { score == nil ? AnalyticsFixtureStatus.scheduled : AnalyticsFixtureStatus.finished }
}

private extension FixtureDetail {
    func toUi(canShare: Bool) -> FixtureDetailUi {
        let finished = (fixture.status as? FixtureStatusFinished)?.score
        return FixtureDetailUi(
            homeTeamId: fixture.homeTeamId,
            homeTeamName: fixture.homeTeamName,
            awayTeamId: fixture.awayTeamId,
            awayTeamName: fixture.awayTeamName,
            startsAt: Date(timeIntervalSince1970: TimeInterval(fixture.startsAt.toEpochMilliseconds()) / 1000),
            venue: fixture.venue,
            address: address?.formatted(),
            score: finished.map { FixtureScoreUi(home: Int($0.homeMatchesWon), away: Int($0.awayMatchesWon)) },
            matches: matches.map { $0.toUi() },
            canShare: canShare
        )
    }
}

private extension VenueAddress {
    func formatted() -> String? {
        let cityLine = [postalCode, city].compactMap { $0 }.joined(separator: " ")
        let line = [street, cityLine.isEmpty ? nil : cityLine].compactMap { $0 }.joined(separator: ", ")
        return line.isEmpty ? nil : line
    }
}

private extension Match {
    func toUi() -> MatchRowUi {
        MatchRowUi(
            id: Int(number),
            number: Int(number),
            isDoubles: kind == .doubles,
            homePlayers: homePlayers.joined(separator: " / "),
            awayPlayers: awayPlayers.joined(separator: " / "),
            score: score.map { FixtureScoreUi(home: Int($0.homeSetsWon), away: Int($0.awaySetsWon)) }
        )
    }
}
