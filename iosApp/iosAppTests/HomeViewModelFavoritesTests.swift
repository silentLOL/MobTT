import Foundation
import Shared
import Testing

@testable import MobTT

@MainActor
struct HomeViewModelFavoritesTests {
    private let club = Club(id: "c1", name: "TTC Olympic", associationId: "w")

    @Test func resolvedFavoritesAppearInTheList() async {
        let resolved = ResolvedFavorite(favorite: FavoriteClub(id: "c1"), name: "TTC Olympic", detail: "WTTV")
        let viewModel = makeViewModel(resolved: [success([resolved])])

        await viewModel.observe()

        #expect(viewModel.uiState.favorites == [HomeFavoriteUi(kind: .club, entityId: "c1", name: "TTC Olympic", detail: "WTTV")])
    }

    @Test func theHeroIsAbsentFromTheListAndReappearsWhenTheHeroChanges() async {
        let hero = ResolvedFavorite(favorite: FavoriteClub(id: "c1"), name: "TTC Olympic", detail: "WTTV")
        let other = ResolvedFavorite(favorite: FavoriteTeam(id: "t1"), name: "Olympic 1", detail: "TTC Olympic")
        // The shared Home stream omits the hero Favorite, then includes it once My Club points elsewhere.
        let viewModel = makeViewModel(resolved: [success([other])])

        await viewModel.observe()

        #expect(viewModel.uiState.favorites.map(\.entityId) == ["t1"])

        let changed = makeViewModel(resolved: [success([other]), success([hero, other])])

        await changed.observe()

        #expect(changed.uiState.favorites.map(\.entityId) == ["c1", "t1"])
    }

    @Test func teamFavoritesAppearInTheListWithTheirClub() async {
        let resolved = ResolvedFavorite(favorite: FavoriteTeam(id: "t1"), name: "Olympic 1", detail: "TTC Olympic")
        let viewModel = makeViewModel(resolved: [success([resolved])])

        await viewModel.observe()

        #expect(viewModel.uiState.favorites == [HomeFavoriteUi(kind: .team, entityId: "t1", name: "Olympic 1", detail: "TTC Olympic")])
    }

    @Test func unavailableFavoritesShowNoneRatherThanStaleOnes() async {
        let resolved = ResolvedFavorite(favorite: FavoriteClub(id: "c1"), name: "TTC Olympic", detail: nil)
        let viewModel = makeViewModel(resolved: [
            success([resolved]),
            DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)),
        ])

        await viewModel.observe()

        #expect(viewModel.uiState.favorites.isEmpty)
    }

    @Test func anUnavailableUserContextIsNotThePromptToChoose() async {
        let viewModel = makeViewModel(
            userContext: [DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil))]
        )

        await viewModel.observe()

        #expect(viewModel.uiState.selection == .unavailable)
    }

    @Test func pickerMarksAnExistingFavoriteSelected() async {
        let viewModel = makeViewModel(favorites: [FavoriteClub(id: "c1") as AnyHashable], clubs: [club])
        await viewModel.observe()

        viewModel.onAction(.addFavoriteClicked)
        await waitUntil { !(viewModel.uiState.picker?.clubs.isEmpty ?? true) }

        #expect(viewModel.uiState.picker?.clubs.map(\.selected) == [true])
    }

    @Test func clickingAnUnselectedEntryAddsTheFavorite() async {
        var added: [Favorite] = []
        let viewModel = makeViewModel(clubs: [club], addFavorite: { added.append($0) })
        await viewModel.observe()

        viewModel.onAction(.pickerClubClicked(id: "c1"))
        await waitUntil { !added.isEmpty }

        #expect(added.compactMap { ($0 as? FavoriteClub)?.id } == ["c1"])
    }

    @Test func browsingPlayersStartsTheDrillDownAndBackReturnsToTheSearch() async {
        let viewModel = makeViewModel(clubs: [club])
        viewModel.onAction(.addFavoriteClicked)
        #expect(viewModel.uiState.picker?.playerDrillDown == nil)

        viewModel.onAction(.browsePlayersClicked)
        await waitUntil { !(viewModel.uiState.picker?.playerDrillDown?.entries.isEmpty ?? true) }
        #expect(viewModel.uiState.picker?.playerDrillDown?.step == .association)

        viewModel.onAction(.pickerDrillDownBackClicked)
        #expect(viewModel.uiState.picker != nil)
        #expect(viewModel.uiState.picker?.playerDrillDown == nil)
    }

    @Test func pickingAPlayerFromTheDrillDownAddsTheFavorite() async {
        var added: [Favorite] = []
        let viewModel = await playerStep(addFavorite: { added.append($0) })

        viewModel.onAction(.pickerDrillDownEntryClicked(id: "p1"))
        await waitUntil { !added.isEmpty }

        #expect(added.compactMap { ($0 as? FavoritePlayer)?.id } == ["p1"])
    }

    @Test func pickingAFavoritePlayerFromTheDrillDownRemovesIt() async {
        var removed: [Favorite] = []
        let viewModel = await playerStep(favorites: [FavoritePlayer(id: "p1") as AnyHashable], removeFavorite: { removed.append($0) })

        #expect(viewModel.uiState.picker?.playerDrillDown?.entries.map(\.selected) == [true, false])
        viewModel.onAction(.pickerDrillDownEntryClicked(id: "p1"))
        await waitUntil { !removed.isEmpty }

        #expect(removed.compactMap { ($0 as? FavoritePlayer)?.id } == ["p1"])
    }

    @Test func theDrillDownFiltersLocallyAndReadsEachStepOnce() async {
        let fixtures = PlayerDrillDownFixtures()
        let viewModel = await playerStep(fixtures: fixtures)

        viewModel.onAction(.pickerQueryChanged("gru"))

        #expect(viewModel.uiState.picker?.playerDrillDown?.entries.map(\.id) == ["p1"])
        #expect(fixtures.reads.players == ["l1"])
    }

    @Test func noConnectionWhileSearchingClubsShowsOneSnackbarAndOneEvent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(clubSearch: { _ in .noConnection }, snackbar: snackbar, analytics: analytics)

        viewModel.onAction(.addFavoriteClicked)
        await waitUntil { !snackbar.messages.isEmpty }

        #expect(viewModel.uiState.picker?.clubs.isEmpty == true)
        #expect(viewModel.uiState.picker?.failure == .noConnection)
        #expect(snackbar.messages == [.noConnection()])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" } == [LoggedEvent("no_connection_shown", ["screen": "home"])])
    }

    @Test func aClubSearchThatFailsForAnotherReasonShowsNoSnackbar() async {
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(clubSearch: { _ in .failed }, snackbar: snackbar)

        viewModel.onAction(.addFavoriteClicked)
        for _ in 0..<20 { await Task.yield() }

        #expect(viewModel.uiState.picker?.clubs.isEmpty == true)
        #expect(viewModel.uiState.picker?.failure == .unavailable)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func noConnectionWhileBrowsingPlayersShowsOneSnackbar() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let loaders = PlayerDrillDownLoaders(
            associations: { .noConnection },
            leagues: { _ in .noConnection },
            players: { _ in .noConnection }
        )
        let viewModel = makeViewModel(snackbar: snackbar, playerLoaders: loaders, analytics: analytics)

        viewModel.onAction(.addFavoriteClicked)
        viewModel.onAction(.browsePlayersClicked)
        await waitUntil { !snackbar.messages.isEmpty }

        #expect(viewModel.uiState.picker?.playerDrillDown?.entries.isEmpty == true)
        #expect(viewModel.uiState.picker?.playerDrillDown?.failure == .noConnection)
        #expect(snackbar.messages == [.noConnection()])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
    }

    @Test func aPickerThatLoadedHasNoFailure() async {
        let viewModel = makeViewModel(clubSearch: { _ in .loaded([]) })

        viewModel.onAction(.addFavoriteClicked)
        for _ in 0..<20 { await Task.yield() }

        #expect(viewModel.uiState.picker?.failure == nil)
    }

    @Test func dismissingThePickerClosesIt() {
        let viewModel = makeViewModel()

        viewModel.onAction(.addFavoriteClicked)
        #expect(viewModel.uiState.picker?.query == "")

        viewModel.onAction(.pickerDismissed)
        #expect(viewModel.uiState.picker == nil)
    }

    /// The picker open at the Player step of the first Verband's first League.
    private func playerStep(
        fixtures: PlayerDrillDownFixtures = PlayerDrillDownFixtures(),
        favorites: Set<AnyHashable> = [],
        addFavorite: @escaping (Favorite) async throws -> Void = { _ in },
        removeFavorite: @escaping (Favorite) async throws -> Void = { _ in }
    ) async -> HomeViewModel {
        let viewModel = makeViewModel(
            favorites: favorites,
            playerLoaders: fixtures.loaders,
            addFavorite: addFavorite,
            removeFavorite: removeFavorite
        )
        await viewModel.observe()
        viewModel.onAction(.addFavoriteClicked)
        viewModel.onAction(.browsePlayersClicked)
        await waitUntil { !(viewModel.uiState.picker?.playerDrillDown?.entries.isEmpty ?? true) }
        viewModel.onAction(.pickerDrillDownEntryClicked(id: "w"))
        await waitUntil { viewModel.uiState.picker?.playerDrillDown?.step == .league && !(viewModel.uiState.picker?.playerDrillDown?.entries.isEmpty ?? true) }
        viewModel.onAction(.pickerDrillDownEntryClicked(id: "l1"))
        await waitUntil { viewModel.uiState.picker?.playerDrillDown?.step == .player && !(viewModel.uiState.picker?.playerDrillDown?.entries.isEmpty ?? true) }
        return viewModel
    }

    @Test func reportsTheScreenViewAndTheDetailsOpenedFromHome() {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics)

        viewModel.screenShown()
        viewModel.onAction(.heroPlayerClicked(id: "p1"))
        viewModel.onAction(.favoriteTeamClicked(id: "t1"))

        #expect(analytics.events == [
            LoggedEvent("screen_view", ["firebase_screen": "home", "firebase_screen_class": "home"]),
            LoggedEvent("detail_opened", ["kind": "player", "id": "p1", "from": "home"]),
            LoggedEvent("detail_opened", ["kind": "team", "id": "t1", "from": "home"]),
        ])
    }

    @Test func togglingAClubFavoriteInThePickerReportsItsKindAndId() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics)
        viewModel.onAction(.addFavoriteClicked)

        viewModel.onAction(.pickerClubClicked(id: "c1"))
        await waitUntil { !analytics.events.isEmpty }

        #expect(analytics.events == [LoggedEvent("favorite_toggled", ["kind": "club", "id": "c1", "enabled": "true"])])
    }

    @Test func searchReportsOnlyTheQueryLengthOncePausedAndNeverTheText() async throws {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, searchSettle: .milliseconds(20))
        viewModel.onAction(.addFavoriteClicked)

        viewModel.onAction(.pickerQueryChanged("o"))
        viewModel.onAction(.pickerQueryChanged("olympic"))
        try await Task.sleep(for: .milliseconds(200))

        #expect(analytics.events == [LoggedEvent("search_performed", ["screen": "home", "query_length": "7"])])
    }

    private func makeViewModel(
        userContext: [DataResult] = [DataResultSuccess(value: UserContextNone.shared)],
        resolved: [DataResult] = [],
        favorites: Set<AnyHashable> = [],
        clubs: [Club] = [],
        clubSearch: ((String) async -> DirectoryLoad<Club>)? = nil,
        snackbar: SnackbarController? = nil,
        playerLoaders: PlayerDrillDownLoaders = PlayerDrillDownFixtures().loaders,
        addFavorite: @escaping (Favorite) async throws -> Void = { _ in },
        removeFavorite: @escaping (Favorite) async throws -> Void = { _ in },
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker(),
        searchSettle: Duration = .seconds(1)
    ) -> HomeViewModel {
        HomeViewModel(
            observeUserContext: finite(userContext),
            observeHomeFavorites: finite(resolved),
            observeFavorites: finite([favorites]),
            loadNextFixture: { _ in noNextFixture },
            addFavorite: addFavorite,
            removeFavorite: removeFavorite,
            playerLoaders: playerLoaders,
            searchClubs: clubSearch ?? { _ in .loaded(clubs) },
            snackbar: snackbar ?? SnackbarController(),
            analytics: analytics,
            searchSettle: searchSettle
        )
    }

    private func success(_ favorites: [ResolvedFavorite]) -> DataResult {
        DataResultSuccess(value: favorites as NSArray)
    }

    private func finite<T>(_ values: [T]) -> AsyncStream<T> {
        AsyncStream { continuation in
            values.forEach { continuation.yield($0) }
            continuation.finish()
        }
    }
}
