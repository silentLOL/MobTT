import Observation
import OSLog
import Shared

@MainActor
@Observable
final class HomeViewModel {
    private var selection: HomeSelectionUi = .none
    private var hasSelection = false
    private var hasFavorites = false
    private var favorites: [HomeFavoriteUi] = []
    private var isChoosingHero = false
    private var isRefreshing = false
    private var lines: [String: HomeLineState] = [:]

    @ObservationIgnored private let observeUserContext: any AsyncSequence<DataResult, Never>
    @ObservationIgnored private let observeHomeFavorites: any AsyncSequence<DataResult, Never>
    @ObservationIgnored private let refreshHome: () async throws -> DataResult
    @ObservationIgnored private let loadNextFixture: (Favorite) async throws -> DataResult
    @ObservationIgnored private var lineTasks: [String: Task<Void, Never>] = [:]
    @ObservationIgnored private let logger = Logger(subsystem: Bundle.main.bundleIdentifier ?? "MobTT", category: "Home")
    @ObservationIgnored private let refresher: PullToRefreshRunner
    @ObservationIgnored private let snackbar: SnackbarController
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screenViews: ScreenViewReporter
    @ObservationIgnored private let eventStream = EventChannel<HomeEvent>()

    init(
        observeUserContext: any AsyncSequence<DataResult, Never> = KoinHelper.shared.observeUserContext(),
        observeHomeFavorites: any AsyncSequence<DataResult, Never> = KoinHelper.shared.observeHomeFavorites(),
        refreshHome: @escaping () async throws -> DataResult = { try await KoinHelper.shared.refreshHome() },
        loadNextFixture: @escaping (Favorite) async throws -> DataResult = { try await KoinHelper.shared.loadHomeNextFixture(card: $0) },
        snackbar: SnackbarController = .shared,
        analytics: any AnalyticsTracker = AppAnalytics.tracker
    ) {
        self.observeUserContext = observeUserContext
        self.observeHomeFavorites = observeHomeFavorites
        self.refreshHome = refreshHome
        self.loadNextFixture = loadNextFixture
        self.snackbar = snackbar
        self.analytics = analytics
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: AnalyticsScreen.home)
        self.refresher = PullToRefreshRunner(screen: AnalyticsScreen.home, analytics: analytics, snackbar: snackbar)
    }

    /// Reports the screen view, once per screen.
    func screenShown() {
        screenViews.report()
    }

    var events: AsyncStream<HomeEvent> { eventStream.stream }

    var uiState: HomeUiState {
        HomeUiState(isLoading: !(hasSelection && hasFavorites), selection: selection, favorites: favorites, isChoosingHero: isChoosingHero, isRefreshing: isRefreshing, lines: lines)
    }

    /// Runs until the calling task is cancelled.
    func observe() async {
        await withTaskGroup(of: Void.self) { group in
            group.addTask { @MainActor in await self.observeSelection() }
            group.addTask { @MainActor in await self.observeResolved() }
        }
    }

    func onAction(_ action: HomeAction) {
        switch action {
        case .chooseClicked:
            isChoosingHero = true
        case .choosePlayerClicked:
            isChoosingHero = false
            eventStream.yield(.chooseMyPlayer)
        case .chooseClubClicked:
            isChoosingHero = false
            eventStream.yield(.chooseMyClub)
        case .chooseDismissed:
            isChoosingHero = false
        case .heroPlayerClicked(let id), .favoritePlayerClicked(let id):
            analytics.detailOpened(kind: AnalyticsKind.player, id: id, from: AnalyticsScreen.home)
            eventStream.yield(.openPlayer(playerId: id))
        case .heroClubClicked(let id), .favoriteClubClicked(let id):
            analytics.detailOpened(kind: AnalyticsKind.club, id: id, from: AnalyticsScreen.home)
            eventStream.yield(.openClub(clubId: id))
        case .favoriteTeamClicked(let id):
            analytics.detailOpened(kind: AnalyticsKind.team, id: id, from: AnalyticsScreen.home)
            eventStream.yield(.openTeam(teamId: id))
        case .nextFixtureClicked(let fixtureId):
            analytics.detailOpened(kind: AnalyticsKind.fixture, id: fixtureId, from: AnalyticsScreen.home)
            eventStream.yield(.openFixture(fixtureId: fixtureId))
        case .addFavoriteClicked:
            eventStream.yield(.chooseFavorite)
        }
    }

    /// A Refresh of the hero and the Favorites, bypassing the cache. A failed read keeps everything as it was. Loading
    /// ignores a pull, and so does a Refresh that is already running. Home has no full-screen error, so a hero that could
    /// not load can be pulled again. Returns when the Refresh is over, so the native spinner ends then.
    func refresh() async {
        guard !uiState.isLoading else { return }
        await refresher.run(
            onRetry: { [weak self] in Task { await self?.refresh() } },
            setRefreshing: { [weak self] refreshing in self?.isRefreshing = refreshing },
            work: { [weak self] in await self?.readFreshData() ?? .failed }
        )
    }

    private func readFreshData() async -> RefreshOutcome {
        let result: DataResult
        do {
            result = try await refreshHome()
        } catch {
            // Only cancellation can throw, and the Refresh is lost with it.
            return .failed
        }
        if let failure = result.refreshFailure { return failure }
        guard case .success(let success) = onEnum(of: result), let fresh = success.value as? HomeContent else { return .failed }
        selection = fresh.userContext.toSelectionUi()
        favorites = fresh.favorites.map { $0.toUi() }
        replaceLines(with: fresh.nextFixtures)
        return .refreshed
    }

    private func observeSelection() async {
        for await result in observeUserContext {
            switch onEnum(of: result) {
            case .success(let success): selection = (success.value as? UserContext)?.toSelectionUi() ?? .none
            case .unavailable: selection = .unavailable
            case .noConnection:
                selection = .unavailable
                reportNoConnection()
            }
            hasSelection = true
            loadMissingLines()
        }
    }

    private func observeResolved() async {
        for await result in observeHomeFavorites {
            switch onEnum(of: result) {
            case .success(let success): favorites = (success.value as? [ResolvedFavorite])?.map { $0.toUi() } ?? []
            case .unavailable: favorites = []
            case .noConnection:
                favorites = []
                reportNoConnection()
            }
            hasFavorites = true
            loadMissingLines()
        }
    }

    private var cards: [String: Favorite] {
        var result: [String: Favorite] = [:]
        if let hero = selection.heroCard, let key = selection.cardKey {
            result[key] = hero
        }
        for favorite in favorites {
            result[favorite.id] = favorite.kind.toDomain(favorite.entityId)
        }
        return result
    }

    /// Starts the line of every card that has none yet, each as its own task, and drops the lines of cards that are gone.
    /// A card that already has a line, loaded or loading, keeps it.
    private func loadMissingLines() {
        let current = cards
        for key in lines.keys where current[key] == nil {
            lines[key] = nil
            lineTasks.removeValue(forKey: key)?.cancel()
        }
        for (key, card) in current where lines[key] == nil {
            lines[key] = .loading
            lineTasks[key] = Task { await self.loadLine(key: key, card: card) }
        }
    }

    private func loadLine(key: String, card: Favorite) async {
        let result = try? await loadNextFixture(card)
        guard !Task.isCancelled, lines[key] == .loading else { return }
        lineTasks[key] = nil
        guard let result, case .success(let success) = onEnum(of: result) else {
            logger.warning("Next Fixture of \(key, privacy: .public) could not be loaded")
            lines[key] = .hidden
            return
        }
        lines[key] = (success.value as? HomeNextFixture).map { .loaded($0.toLineUi()) } ?? .hidden
    }

    /// A successful Refresh read every card again: its lines replace all the old ones, and a card it did not return has none.
    private func replaceLines(with fixtures: [HomeCardFixture]) {
        lineTasks.values.forEach { $0.cancel() }
        lineTasks = [:]
        var fresh: [String: HomeLineState] = [:]
        for entry in fixtures {
            fresh[entry.card.key] = entry.nextFixture.map { .loaded($0.toLineUi()) } ?? .hidden
        }
        lines = Dictionary(uniqueKeysWithValues: cards.keys.map { ($0, fresh[$0] ?? .hidden) })
    }

    /// Home has no retry of its own, so the snackbar only says why Home came up empty.
    private func reportNoConnection() {
        if snackbar.show(.noConnection()) {
            analytics.noConnectionShown(screen: AnalyticsScreen.home)
        }
    }
}

private extension FavoriteKind {
    func toDomain(_ entityId: String) -> Favorite {
        switch self {
        case .player: FavoritePlayer(id: entityId)
        case .club: FavoriteClub(id: entityId)
        case .team: FavoriteTeam(id: entityId)
        }
    }
}

private extension Favorite {
    var key: String {
        switch onEnum(of: self) {
        case .player(let favorite): FavoriteKind.player.key(for: favorite.id)
        case .club(let favorite): FavoriteKind.club.key(for: favorite.id)
        case .team(let favorite): FavoriteKind.team.key(for: favorite.id)
        }
    }
}

private extension ResolvedFavorite {
    func toUi() -> HomeFavoriteUi {
        switch onEnum(of: favorite) {
        case .player(let player): HomeFavoriteUi(kind: .player, entityId: player.id, name: name, detail: detail)
        case .club(let club): HomeFavoriteUi(kind: .club, entityId: club.id, name: name, detail: detail)
        case .team(let team): HomeFavoriteUi(kind: .team, entityId: team.id, name: name, detail: detail)
        }
    }
}

private extension HomeSelectionUi {
    var heroCard: Favorite? {
        switch self {
        case .player(_, _, _, let playerId): FavoritePlayer(id: playerId)
        case .club(_, _, let clubId): FavoriteClub(id: clubId)
        case .none, .unavailable: nil
        }
    }
}

private extension UserContext {
    func toSelectionUi() -> HomeSelectionUi {
        switch onEnum(of: self) {
        case .none: .none
        case .myPlayer(let context):
            .player(name: context.player.name, clubName: context.club.name, associationName: context.association.code, playerId: context.player.id)
        case .myClub(let context):
            .club(name: context.club.name, associationName: context.association.code, clubId: context.club.id)
        }
    }
}
