import Foundation
import Observation
import Shared

@MainActor
@Observable
final class TeamDetailViewModel {
    private(set) var uiState: TeamDetailUiState = .loading

    @ObservationIgnored private let eventStream = EventChannel<TeamDetailEvent>()
    var events: AsyncStream<TeamDetailEvent> { eventStream.stream }

    private let teamId: String
    private var loadTask: Task<Void, Never>?
    @ObservationIgnored private var favorites: Set<AnyHashable> = []

    private let loadDetail: (String) async throws -> DataResult
    @ObservationIgnored private let observeFavorites: any AsyncSequence<Set<AnyHashable>, Never>
    @ObservationIgnored private let addFavorite: (Favorite) async throws -> Void
    @ObservationIgnored private let removeFavorite: (Favorite) async throws -> Void
    @ObservationIgnored private let rememberPlayer: (Player) async throws -> Void
    @ObservationIgnored private var clubId: String?
    @ObservationIgnored private let snackbar: SnackbarController
    @ObservationIgnored private let teamShareEnabled: Bool
    @ObservationIgnored private let linkTo: (String) -> String?
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screenViews: ScreenViewReporter

    init(
        teamId: String,
        loadDetail: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.loadTeamDetail(teamId: $0) },
        observeFavorites: any AsyncSequence<Set<AnyHashable>, Never> = KoinHelper.shared.getObserveFavoritesUseCase().invoke(),
        addFavorite: @escaping (Favorite) async throws -> Void = { try await KoinHelper.shared.getAddFavoriteUseCase().invoke(favorite: $0) },
        removeFavorite: @escaping (Favorite) async throws -> Void = { try await KoinHelper.shared.getRemoveFavoriteUseCase().invoke(favorite: $0) },
        rememberPlayer: @escaping (Player) async throws -> Void = { try await KoinHelper.shared.getRememberPlayerUseCase().invoke(player: $0) },
        snackbar: SnackbarController = .shared,
        teamShareEnabled: Bool = KoinHelper.shared.isTeamShareEnabled(),
        linkTo: @escaping (String) -> String? = { KoinHelper.shared.teamLink(teamId: $0) },
        analytics: any AnalyticsTracker = AppAnalytics.tracker
    ) {
        self.teamId = teamId
        self.loadDetail = loadDetail
        self.observeFavorites = observeFavorites
        self.addFavorite = addFavorite
        self.removeFavorite = removeFavorite
        self.rememberPlayer = rememberPlayer
        self.snackbar = snackbar
        self.teamShareEnabled = teamShareEnabled
        self.linkTo = linkTo
        self.analytics = analytics
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: AnalyticsScreen.teamDetail)
    }

    /// Reports the screen view, once per screen.
    func screenShown() {
        screenViews.report()
    }

    /// Follows the Favorites until the calling task is cancelled. The load itself runs from `loadIfNeeded()`.
    func observe() async {
        for await set in observeFavorites {
            favorites = set
            refreshFavorite()
        }
    }

    /// Starts the first load once. It runs outside the view's task, so leaving and returning to the screen neither reloads nor strands it on `.loading`.
    func loadIfNeeded() {
        guard loadTask == nil else { return }
        loadTask = Task { await load() }
    }

    func onAction(_ action: TeamDetailAction) {
        switch action {
        case .retryClicked:
            loadTask?.cancel()
            loadTask = Task { await load() }
        case .favoriteClicked:
            toggleFavorite()
        case .shareClicked:
            shareTeam()
        case .leagueClicked(let leagueId):
            analytics.detailOpened(kind: AnalyticsKind.league, id: leagueId, from: AnalyticsScreen.teamDetail)
            eventStream.yield(.openLeague(leagueId: leagueId, teamId: teamId))
        case .playerClicked(let playerId, let name):
            openPlayer(playerId: playerId, name: name)
        }
    }

    private func openPlayer(playerId: String, name: String) {
        guard let clubId else { return }
        analytics.detailOpened(kind: AnalyticsKind.player, id: playerId, from: AnalyticsScreen.teamDetail)
        Task {
            try? await rememberPlayer(Player(id: playerId, name: name, clubId: clubId))
            eventStream.yield(.openPlayer(playerId: playerId))
        }
    }

    private func shareTeam() {
        guard case .content(let detail) = uiState, detail.canShare else { return }
        analytics.teamShareTapped()
        var share = detail.share
        share.link = linkTo(teamId)
        eventStream.yield(.shareTeam(share))
    }

    private func refreshFavorite() {
        guard case .content(var detail) = uiState else { return }
        let isFavorite = isFavoriteTeam
        guard detail.isFavorite != isFavorite else { return }
        detail.isFavorite = isFavorite
        uiState = .content(detail)
    }

    private var isFavoriteTeam: Bool {
        favorites.contains { ($0 as? FavoriteTeam)?.id == teamId }
    }

    private func toggleFavorite() {
        guard case .content(let detail) = uiState else { return }
        let favorite = FavoriteTeam(id: teamId)
        Task {
            let saved = detail.isFavorite ? (try? await removeFavorite(favorite)) != nil : (try? await addFavorite(favorite)) != nil
            if saved {
                analytics.favoriteToggled(kind: AnalyticsKind.team, id: teamId, enabled: !detail.isFavorite)
            }
        }
    }

    /// The inline error stays; the snackbar says why, and its Retry is the screen's own.
    private func reportNoConnection() {
        if snackbar.show(.noConnection(onRetry: { [weak self] in self?.onAction(.retryClicked) })) {
            analytics.noConnectionShown(screen: AnalyticsScreen.teamDetail)
        }
    }

    private func load() async {
        uiState = .loading
        do {
            let result = try await loadDetail(teamId)
            guard !Task.isCancelled else { return }
            switch onEnum(of: result) {
            case .success(let success):
                let detail = success.value as? TeamDetail
                clubId = detail?.team.clubId
                uiState = detail.map { .content($0.toUi(isFavorite: isFavoriteTeam, shareEnabled: teamShareEnabled)) } ?? .error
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

private extension TeamDetail {
    func toUi(isFavorite: Bool, shareEnabled: Bool) -> TeamDetailUi {
        TeamDetailUi(
            teamName: team.name,
            clubName: clubName,
            league: leagueUi(),
            lineup: lineup.map { LineupPlayerUi(id: $0.playerId, name: $0.name, rcPoints: $0.rcPoints?.intValue) },
            isFavorite: isFavorite,
            shareEnabled: shareEnabled
        )
    }
}

extension TeamDetail {
    /// The Team's League card; nil when the Team has no League.
    func leagueUi() -> TeamLeagueUi? {
        league.map {
            TeamLeagueUi(
                id: $0.id,
                name: $0.name,
                standing: standing.map { StandingUi(position: Int($0.position), played: Int($0.played), points: Int($0.points)) },
                nextFixture: nextFixture.toUi()
            )
        }
    }
}
