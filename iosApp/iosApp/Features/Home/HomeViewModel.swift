import Observation
import Shared

@MainActor
@Observable
final class HomeViewModel {
    private var selection: HomeSelectionUi = .none
    private var hasSelection = false
    private var hasFavorites = false
    private var favorites: [HomeFavoriteUi] = []
    private var favoriteKeys: Set<String> = []
    private var pickerQuery: String?
    private var isChoosingHero = false
    private var browsingPlayers = false
    private let playerDrillDown: PlayerDrillDown
    private var pickerClubs: [Club] = []
    private var pickerFailure: DirectoryLoadFailure?
    private var searchTask: Task<Void, Never>?
    private var isRefreshing = false

    @ObservationIgnored private let observeUserContext: any AsyncSequence<DataResult, Never>
    @ObservationIgnored private let observeHomeFavorites: any AsyncSequence<DataResult, Never>
    @ObservationIgnored private let observeFavorites: any AsyncSequence<Set<AnyHashable>, Never>
    @ObservationIgnored private let refreshHome: () async throws -> DataResult
    @ObservationIgnored private let refresher: PullToRefreshRunner
    @ObservationIgnored private let addFavorite: (Favorite) async throws -> Void
    @ObservationIgnored private let removeFavorite: (Favorite) async throws -> Void
    @ObservationIgnored private let searchClubs: (String) async -> DirectoryLoad<Club>
    @ObservationIgnored private let snackbar: SnackbarController
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screenViews: ScreenViewReporter
    @ObservationIgnored private let searchEvents: SearchEvents
    @ObservationIgnored private let eventStream = EventChannel<HomeEvent>()

    init(
        observeUserContext: any AsyncSequence<DataResult, Never> = KoinHelper.shared.observeUserContext(),
        observeHomeFavorites: any AsyncSequence<DataResult, Never> = KoinHelper.shared.observeHomeFavorites(),
        observeFavorites: any AsyncSequence<Set<AnyHashable>, Never> = KoinHelper.shared.getObserveFavoritesUseCase().invoke(),
        refreshHome: @escaping () async throws -> DataResult = { try await KoinHelper.shared.refreshHome() },
        addFavorite: @escaping (Favorite) async throws -> Void = { try await KoinHelper.shared.getAddFavoriteUseCase().invoke(favorite: $0) },
        removeFavorite: @escaping (Favorite) async throws -> Void = { try await KoinHelper.shared.getRemoveFavoriteUseCase().invoke(favorite: $0) },
        playerLoaders: PlayerDrillDownLoaders = .live,
        searchClubs: @escaping (String) async -> DirectoryLoad<Club> = { query in await .read { try await KoinHelper.shared.searchClubs(query: query) } },
        snackbar: SnackbarController = .shared,
        analytics: any AnalyticsTracker = AppAnalytics.tracker,
        searchSettle: Duration = .seconds(1)
    ) {
        self.observeUserContext = observeUserContext
        self.observeHomeFavorites = observeHomeFavorites
        self.observeFavorites = observeFavorites
        self.refreshHome = refreshHome
        self.addFavorite = addFavorite
        self.removeFavorite = removeFavorite
        self.playerDrillDown = PlayerDrillDown(loaders: playerLoaders)
        self.searchClubs = searchClubs
        self.snackbar = snackbar
        self.analytics = analytics
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: AnalyticsScreen.home)
        self.refresher = PullToRefreshRunner(screen: AnalyticsScreen.home, analytics: analytics, snackbar: snackbar)
        self.searchEvents = SearchEvents(tracker: analytics, screen: AnalyticsScreen.home, settle: searchSettle)
        self.playerDrillDown.onNoConnection = { [weak self] in self?.reportNoConnection() }
    }

    /// Reports the screen view, once per screen.
    func screenShown() {
        screenViews.report()
    }

    var events: AsyncStream<HomeEvent> { eventStream.stream }

    var uiState: HomeUiState {
        HomeUiState(isLoading: !(hasSelection && hasFavorites), selection: selection, favorites: favorites, picker: pickerQuery.map(pickerUi), isChoosingHero: isChoosingHero, isRefreshing: isRefreshing)
    }

    /// Runs until the calling task is cancelled.
    func observe() async {
        await withTaskGroup(of: Void.self) { group in
            group.addTask { @MainActor in await self.observeSelection() }
            group.addTask { @MainActor in await self.observeResolved() }
            group.addTask { @MainActor in await self.observeKeys() }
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
        case .addFavoriteClicked:
            browsingPlayers = false
            pickerClubs = []
            pickerFailure = nil
            updatePickerQuery("")
        case .browsePlayersClicked:
            browsingPlayers = true
            playerDrillDown.start()
        case .pickerDrillDownEntryClicked(let id):
            if case .player(let playerId) = playerDrillDown.select(id) {
                toggle(kind: .player, entityId: playerId)
            }
        case .pickerDrillDownBackClicked:
            if !playerDrillDown.back() {
                playerDrillDown.cancel()
                browsingPlayers = false
            }
        case .pickerQueryChanged(let query):
            searchEvents.queryChanged(query)
            if browsingPlayers {
                playerDrillDown.setQuery(query)
            } else {
                updatePickerQuery(query)
            }
        case .pickerClubClicked(let id):
            toggle(kind: .club, entityId: id)
        case .pickerDismissed:
            searchTask?.cancel()
            playerDrillDown.cancel()
            browsingPlayers = false
            pickerQuery = nil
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
        }
    }

    /// Home has no retry of its own, so the snackbar only says why Home or its picker came up empty.
    private func reportNoConnection() {
        if snackbar.show(.noConnection()) {
            analytics.noConnectionShown(screen: AnalyticsScreen.home)
        }
    }

    private func observeKeys() async {
        for await set in observeFavorites {
            favoriteKeys = Set(set.compactMap { ($0 as? Favorite)?.key })
        }
    }

    private func toggle(kind: FavoriteKind, entityId: String) {
        let isFavorite = favoriteKeys.contains(kind.key(for: entityId))
        let favorite = kind.toDomain(entityId)
        Task {
            let saved = isFavorite ? (try? await removeFavorite(favorite)) != nil : (try? await addFavorite(favorite)) != nil
            if saved {
                analytics.favoriteToggled(kind: kind.analyticsKind, id: entityId, enabled: !isFavorite)
            }
        }
    }

    private func updatePickerQuery(_ query: String) {
        pickerQuery = query
        searchTask?.cancel()
        searchTask = Task {
            let load = await searchClubs(query)
            guard !Task.isCancelled else { return }
            if load.isNoConnection {
                reportNoConnection()
            }
            // Results for an earlier query are kept until the new ones arrive, so the list does not flicker empty while typing.
            pickerClubs = load.items
            pickerFailure = load.failure
        }
    }

    private func pickerUi(for query: String) -> FavoritePickerUi {
        FavoritePickerUi(
            query: query,
            clubs: pickerClubs.map {
                DirectoryEntryUi(
                    id: $0.id,
                    title: $0.name,
                    subtitle: nil,
                    selected: favoriteKeys.contains(FavoriteKind.club.key(for: $0.id))
                )
            },
            playerDrillDown: browsingPlayers ? playerDrillDown.ui { favoriteKeys.contains(FavoriteKind.player.key(for: $0)) } : nil,
            failure: pickerFailure
        )
    }
}

private extension FavoriteKind {
    var analyticsKind: String {
        switch self {
        case .player: AnalyticsKind.player
        case .club: AnalyticsKind.club
        case .team: AnalyticsKind.team
        }
    }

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
