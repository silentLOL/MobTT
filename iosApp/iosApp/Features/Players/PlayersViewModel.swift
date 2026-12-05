import Foundation
import Observation
import Shared

/// XTTV cannot search Players by name, so they are found Verband, then Club, then by typing: each list is read when
/// its step is entered and typing only filters it on the device.
@MainActor
@Observable
final class PlayersViewModel {
    private let mode: PlayersMode
    private let source: String

    private struct Choice {
        let id: String
        let name: String
    }

    private enum Loaded<Value> {
        case idle
        case loading
        case failed
        case ready(Value)
    }

    private var association: Choice?
    private var club: Choice?
    private var query = ""
    private var sheetKind: PlayersSheetKind?
    private var sheetQuery = ""
    private var associations: Loaded<[Choice]> = .idle
    private var clubs: Loaded<[Choice]> = .idle
    private var players: Loaded<ClubPlayers> = .idle
    private var isRefreshing = false

    @ObservationIgnored private var sheetTask: Task<Void, Never>?
    @ObservationIgnored private var playersTask: Task<Void, Never>?
    @ObservationIgnored private let loadAssociations: () async throws -> DataResult
    @ObservationIgnored private let loadClubs: (String) async throws -> DataResult
    @ObservationIgnored private let loadPlayers: (String) async throws -> DataResult
    @ObservationIgnored private let refreshPlayers: (String) async throws -> DataResult
    @ObservationIgnored private let refresher: PullToRefreshRunner
    @ObservationIgnored private let rememberPlayer: (Player) async throws -> Void
    @ObservationIgnored private let setMyPlayer: (String) async throws -> Void
    @ObservationIgnored private let isFavoritePlayer: (String) async -> Bool
    @ObservationIgnored private let addFavorite: (Favorite) async throws -> Void
    @ObservationIgnored private let setMyClub: (String) async throws -> Void
    @ObservationIgnored private let snackbar: SnackbarController
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screen: String
    @ObservationIgnored private let screenViews: ScreenViewReporter
    @ObservationIgnored private let searchEvents: SearchEvents
    @ObservationIgnored private let eventStream = EventChannel<PlayersEvent>()

    var events: AsyncStream<PlayersEvent> { eventStream.stream }

    init(
        mode: PlayersMode = .browse,
        source: String = AnalyticsSource.home,
        loadAssociations: @escaping () async throws -> DataResult = { try await KoinHelper.shared.listAssociations() },
        loadClubs: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.listAssociationClubs(associationId: $0) },
        loadPlayers: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.listClubPlayers(clubId: $0) },
        refreshPlayers: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.refreshClubPlayers(clubId: $0) },
        rememberPlayer: @escaping (Player) async throws -> Void = { try await KoinHelper.shared.getRememberPlayerUseCase().invoke(player: $0) },
        setMyPlayer: @escaping (String) async throws -> Void = { try await KoinHelper.shared.getSetMyPlayerUseCase().invoke(playerId: $0) },
        isFavoritePlayer: @escaping (String) async -> Bool = { playerId in
            for await favorites in KoinHelper.shared.getObserveFavoritesUseCase().invoke() {
                return favorites.contains { ($0 as? FavoritePlayer)?.id == playerId }
            }
            return false
        },
        addFavorite: @escaping (Favorite) async throws -> Void = { try await KoinHelper.shared.getAddFavoriteUseCase().invoke(favorite: $0) },
        setMyClub: @escaping (String) async throws -> Void = { try await KoinHelper.shared.getSetMyClubUseCase().invoke(clubId: $0) },
        snackbar: SnackbarController = .shared,
        analytics: any AnalyticsTracker = AppAnalytics.tracker,
        searchSettle: Duration = .seconds(1)
    ) {
        self.mode = mode
        self.source = source
        self.loadAssociations = loadAssociations
        self.loadClubs = loadClubs
        self.loadPlayers = loadPlayers
        self.refreshPlayers = refreshPlayers
        self.rememberPlayer = rememberPlayer
        self.setMyPlayer = setMyPlayer
        self.isFavoritePlayer = isFavoritePlayer
        self.addFavorite = addFavorite
        self.setMyClub = setMyClub
        self.snackbar = snackbar
        self.analytics = analytics
        let screen = switch mode {
        case .browse: AnalyticsScreen.players
        case .myPlayer, .favorite: AnalyticsScreen.choosePlayer
        case .myClub, .pickClub: AnalyticsScreen.chooseClub
        }
        self.screen = screen
        self.refresher = PullToRefreshRunner(screen: screen, analytics: analytics, snackbar: snackbar)
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: screen)
        self.searchEvents = SearchEvents(tracker: analytics, screen: screen, settle: searchSettle)
    }

    /// Reports the screen view, once per screen.
    func screenShown() {
        screenViews.report()
    }

    var uiState: PlayersUiState {
        PlayersUiState(
            associationName: association?.name,
            clubName: club?.name,
            query: query,
            list: listUi,
            showsPlayers: mode.showsPlayers,
            sheet: sheetKind.map { PlayersSheetUi(kind: $0, query: sheetQuery, content: sheetContent($0)) },
            isRefreshing: isRefreshing
        )
    }

    func onAction(_ action: PlayersAction) {
        switch action {
        case .associationRowClicked: openSheet(.association)
        case .clubRowClicked: if association != nil { openSheet(.club) }
        case .sheetQueryChanged(let text):
            sheetQuery = text
            searchEvents.queryChanged(text)
        case .sheetEntryClicked(let id): choose(id: id)
        case .sheetRetryClicked: if let sheetKind { loadSheet(sheetKind, force: true) }
        case .sheetDismissed: closeSheet()
        case .queryChanged(let text):
            query = text
            searchEvents.queryChanged(text)
        case .playerClicked(let playerId, let name): openPlayer(playerId: playerId, name: name)
        case .retryClicked: if let club { loadClubPlayers(club) }
        }
    }

    /// A Refresh of the Club's Players, bypassing the cache. A failed read keeps the list as it was. Only a loaded list
    /// responds to a pull; loading, the error, the empty states and a Refresh already running ignore it. Returns when
    /// the Refresh is over, so the native spinner ends then.
    func refresh() async {
        guard let club, canRefresh else { return }
        await refresher.run(
            onRetry: { [weak self] in Task { await self?.refresh() } },
            setRefreshing: { [weak self] refreshing in self?.isRefreshing = refreshing },
            work: { [weak self] in await self?.readFreshPlayers(club: club) ?? .failed }
        )
    }

    private var canRefresh: Bool {
        if case .players = listUi { true } else { false }
    }

    private func readFreshPlayers(club: Choice) async -> RefreshOutcome {
        let result: DataResult
        do {
            result = try await refreshPlayers(club.id)
        } catch {
            // Only a cancellation throws, and the Refresh did not finish.
            return .failed
        }
        if let failure = result.refreshFailure { return failure }
        guard case .success(let success) = onEnum(of: result), let fresh = success.value as? ClubPlayers else { return .failed }
        // Another Club may have been chosen while the Refresh ran; its list is not this one.
        if self.club?.id == club.id {
            players = .ready(fresh)
        }
        return .refreshed
    }

    private var listUi: PlayersListUi {
        guard club != nil else { return .noClub }
        switch players {
        case .idle, .loading: return .loading
        case .failed: return .error
        case .ready(let clubPlayers):
            switch onEnum(of: clubPlayers) {
            case .noTeams: return .noTeams
            case .listed(let listed):
                let matching = listed.players.filter { query.isEmpty || $0.name.localizedCaseInsensitiveContains(query) }
                return .players(matching.map { PlayerRowUi(id: $0.playerId, name: $0.name, rcPoints: $0.rcPoints?.intValue) })
            }
        }
    }

    private func sheetContent(_ kind: PlayersSheetKind) -> PlayersSheetContent {
        let (state, selected) = kind == .association ? (associations, association?.id) : (clubs, club?.id)
        switch state {
        case .idle, .loading: return .loading
        case .failed: return .error
        case .ready(let all):
            let matching = all.filter { sheetQuery.isEmpty || $0.name.localizedCaseInsensitiveContains(sheetQuery) }
            return .entries(matching.map { DirectoryEntryUi(id: $0.id, title: $0.name, subtitle: nil, selected: $0.id == selected) })
        }
    }

    private func openSheet(_ kind: PlayersSheetKind) {
        sheetKind = kind
        sheetQuery = ""
        loadSheet(kind, force: false)
    }

    private func closeSheet() {
        sheetTask?.cancel()
        sheetKind = nil
        sheetQuery = ""
    }

    private func loadSheet(_ kind: PlayersSheetKind, force: Bool) {
        switch kind {
        case .association:
            if case .ready = associations, !force { return }
            associations = .loading
            sheetTask?.cancel()
            sheetTask = Task { [loadAssociations] in
                let result = await self.read(loadAssociations, onNoConnection: reportSheetNoConnection) { ($0 as? [Association])?.map { Choice(id: $0.id, name: $0.code) } }
                guard !Task.isCancelled else { return }
                associations = result
            }
        case .club:
            guard let association else { return }
            if case .ready = clubs, !force { return }
            clubs = .loading
            sheetTask?.cancel()
            sheetTask = Task { [loadClubs] in
                let result = await self.read({ try await loadClubs(association.id) }, onNoConnection: reportSheetNoConnection) { ($0 as? [Club])?.map { Choice(id: $0.id, name: $0.name) } }
                guard !Task.isCancelled else { return }
                clubs = result
            }
        }
    }

    private func choose(id: String) {
        switch sheetKind {
        case .association:
            guard case .ready(let all) = associations, let entry = all.first(where: { $0.id == id }) else { return }
            if association?.id != entry.id {
                association = entry
                clubs = .idle
                clearClub()
            }
        case .club:
            guard case .ready(let all) = clubs, let entry = all.first(where: { $0.id == id }) else { return }
            if !mode.showsPlayers {
                club = entry
                chooseClub(entry)
            } else if club?.id != entry.id {
                club = entry
                query = ""
                loadClubPlayers(entry)
            }
        case nil:
            return
        }
        closeSheet()
    }

    private func clearClub() {
        playersTask?.cancel()
        club = nil
        query = ""
        players = .idle
    }

    private func loadClubPlayers(_ club: Choice) {
        players = .loading
        playersTask?.cancel()
        playersTask = Task { [loadPlayers] in
            let result = await self.read({ try await loadPlayers(club.id) }, onNoConnection: reportNoConnection) { ($0 as? ClubPlayers) }
            guard !Task.isCancelled else { return }
            players = result
        }
    }

    /// The Club is the end of the flow: it is either saved as My Club or handed to the caller.
    private func chooseClub(_ club: Choice) {
        Task {
            if mode == .myClub {
                guard (try? await setMyClub(club.id)) != nil else { return }
                analytics.myClubSelected(source: source)
                eventStream.yield(.done)
            } else {
                eventStream.yield(.clubChosen(clubId: club.id))
            }
        }
    }

    private func openPlayer(playerId: String, name: String) {
        guard let club else { return }
        Task {
            if mode == .myPlayer {
                // A failed save keeps the screen open so the Player can be tapped again.
                guard (try? await rememberPlayer(Player(id: playerId, name: name, clubId: club.id))) != nil,
                      (try? await setMyPlayer(playerId)) != nil else { return }
                analytics.myPlayerSelected(source: source)
                eventStream.yield(.done)
            } else if mode == .favorite {
                // A failed save keeps the screen open so the Player can be tapped again. A Player who already is a Favorite only closes the flow.
                guard (try? await rememberPlayer(Player(id: playerId, name: name, clubId: club.id))) != nil else { return }
                let favorite = FavoritePlayer(id: playerId)
                if await !isFavoritePlayer(playerId) {
                    guard (try? await addFavorite(favorite)) != nil else { return }
                    analytics.favoriteToggled(kind: AnalyticsKind.player, id: playerId, enabled: true)
                }
                eventStream.yield(.done)
            } else {
                try? await rememberPlayer(Player(id: playerId, name: name, clubId: club.id))
                analytics.detailOpened(kind: AnalyticsKind.player, id: playerId, from: screen)
                eventStream.yield(.openPlayer(playerId: playerId))
            }
        }
    }

    /// The inline error stays; the snackbar says why, and its Retry is the screen's own.
    private func reportNoConnection() {
        if snackbar.show(.noConnection(onRetry: { [weak self] in self?.onAction(.retryClicked) })) {
            analytics.noConnectionShown(screen: screen)
        }
    }

    /// A sheet that could not load keeps its error and its own retry; the snackbar says why and offers the same retry.
    private func reportSheetNoConnection() {
        if snackbar.show(.noConnection(onRetry: { [weak self] in self?.onAction(.sheetRetryClicked) })) {
            analytics.noConnectionShown(screen: screen)
        }
    }

    /// A rejected read, or a payload of the wrong shape, is a failed load; cancellation never reaches the caller's state. `onNoConnection` runs when the failure was the device having no internet connection.
    private func read<Value>(_ load: () async throws -> DataResult, onNoConnection: (() -> Void)? = nil, map: (Any?) -> Value?) async -> Loaded<Value> {
        guard let result = try? await load() else { return .failed }
        switch onEnum(of: result) {
        case .success(let success): return map(success.value).map { .ready($0) } ?? .failed
        case .unavailable: return .failed
        case .noConnection:
            onNoConnection?()
            return .failed
        }
    }
}
