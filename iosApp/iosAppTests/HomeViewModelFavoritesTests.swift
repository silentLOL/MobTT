import Foundation
import Shared
import Testing

@testable import MobTT

@MainActor
struct HomeViewModelFavoritesTests {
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

    @Test func addingAFavoriteOpensThePlayersSelection() async {
        let viewModel = makeViewModel()
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.addFavoriteClicked)

        guard case .chooseFavorite? = await events.next() else { Issue.record("expected chooseFavorite"); return }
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

    private func makeViewModel(
        userContext: [DataResult] = [DataResultSuccess(value: UserContextNone.shared)],
        resolved: [DataResult] = [],
        snackbar: SnackbarController? = nil,
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker()
    ) -> HomeViewModel {
        HomeViewModel(
            observeUserContext: finite(userContext),
            observeHomeFavorites: finite(resolved),
            loadNextFixture: { _ in noNextFixture },
            snackbar: snackbar ?? SnackbarController(),
            analytics: analytics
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
