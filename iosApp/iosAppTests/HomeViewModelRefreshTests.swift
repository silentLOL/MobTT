import Foundation
import Shared
import Testing

@testable import MobTT

@MainActor
struct HomeViewModelRefreshTests {
    private let club = Club(id: "c1", name: "TTC Olympic", associationId: "w")
    private let association = Association(id: "w", name: "WTTV", code: "WTTV")

    private func context(clubName: String) -> UserContext {
        UserContextMyClub(club: Club(id: "c1", name: clubName, associationId: "w"), association: association)
    }

    private func favorite(_ name: String) -> ResolvedFavorite {
        ResolvedFavorite(favorite: FavoriteTeam(id: "t1"), name: name, detail: "TTC Olympic")
    }

    private func fresh(
        clubName: String = "TTC Olympic Wien",
        favorites: [ResolvedFavorite]? = nil,
        nextFixtures: [HomeCardFixture] = []
    ) -> DataResult {
        DataResultSuccess(value: HomeContent(
            userContext: context(clubName: clubName),
            favorites: favorites ?? [favorite("Olympic 1 neu")],
            nextFixtures: nextFixtures
        ))
    }

    private var noConnection: DataResult { DataResultNoConnection(error: NoConnection(message: "offline", cause: nil)) }
    private var unavailable: DataResult { DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

    private func pulls(_ analytics: RecordingAnalyticsTracker) -> [LoggedEvent] {
        analytics.events.filter { $0.name == "pull_to_refresh" }
    }

    /// A Home that has loaded its hero and one Favorite.
    private func loaded(
        refreshHome: @escaping () async throws -> DataResult,
        loadNextFixture: @escaping (Favorite) async throws -> DataResult = { _ in noNextFixture },
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker(),
        snackbar: SnackbarController? = nil,
        isLoading: Bool = false
    ) async -> HomeViewModel {
        let viewModel = HomeViewModel(
            observeUserContext: finite(isLoading ? [] : [DataResultSuccess(value: context(clubName: "TTC Olympic"))]),
            observeHomeFavorites: finite(isLoading ? [] : [DataResultSuccess(value: [favorite("Olympic 1")] as NSArray)]),
            observeFavorites: finite([Set<AnyHashable>()]),
            refreshHome: refreshHome,
            loadNextFixture: loadNextFixture,
            addFavorite: { _ in },
            removeFavorite: { _ in },
            playerLoaders: PlayerDrillDownFixtures().loaders,
            searchClubs: { _ in .loaded([]) },
            snackbar: snackbar ?? SnackbarController(),
            analytics: analytics
        )
        await viewModel.observe()
        await waitUntil { !viewModel.uiState.lines.values.contains(.loading) }
        return viewModel
    }

    @Test func aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() async {
        let analytics = RecordingAnalyticsTracker()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = await loaded(refreshHome: {
            for await _ in gate { break }
            return self.fresh()
        }, analytics: analytics)

        let pull = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }

        #expect(viewModel.uiState.isRefreshing)
        #expect(viewModel.uiState.selection == .club(name: "TTC Olympic", associationName: "WTTV", clubId: "c1"))
        #expect(viewModel.uiState.favorites.map(\.name) == ["Olympic 1"])
        open.yield()
        await pull.value

        #expect(!viewModel.uiState.isRefreshing)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "home", "result": "success"])])
    }

    @Test func aPullReplacesTheHeroAndTheFavoritesWithFreshReads() async {
        let viewModel = await loaded(refreshHome: { self.fresh() })

        await viewModel.refresh()

        #expect(viewModel.uiState.selection == .club(name: "TTC Olympic Wien", associationName: "WTTV", clubId: "c1"))
        #expect(viewModel.uiState.favorites.map(\.name) == ["Olympic 1 neu"])
    }

    @Test func aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await loaded(refreshHome: { self.noConnection }, analytics: analytics, snackbar: snackbar)
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "home", "result": "failure"])])
    }

    @Test func aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await loaded(refreshHome: { self.unavailable }, analytics: analytics, snackbar: snackbar)
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.refreshFailed()])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.isEmpty)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "home", "result": "failure"])])
    }

    @Test func theOfflineSnackbarOfAPullRetriesThePull() async {
        var offline = true
        let snackbar = SnackbarController()
        let viewModel = await loaded(refreshHome: { offline ? self.noConnection : self.fresh() }, snackbar: snackbar)
        await viewModel.refresh()

        offline = false
        snackbar.performAction()
        for _ in 0..<100 where viewModel.uiState.favorites.map(\.name) != ["Olympic 1 neu"] {
            await Task.yield()
        }

        #expect(viewModel.uiState.favorites.map(\.name) == ["Olympic 1 neu"])
    }

    @Test func aPullWhileLoadingDoesNothing() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await loaded(refreshHome: {
            refreshes += 1
            return self.fresh()
        }, analytics: analytics, isLoading: true)

        await viewModel.refresh()

        #expect(viewModel.uiState.isLoading)
        #expect(refreshes == 0)
        #expect(pulls(analytics).isEmpty)
    }

    @Test func aSecondPullWhileOneRunsIsIgnored() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = await loaded(refreshHome: {
            refreshes += 1
            for await _ in gate { break }
            return self.fresh()
        }, analytics: analytics)

        let first = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }
        await viewModel.refresh()
        open.yield()
        await first.value

        #expect(refreshes == 1)
        #expect(pulls(analytics).count == 1)
    }

    @Test func aFailedPullCanBePulledAgainAtOnce() async {
        var attempts = 0
        let viewModel = await loaded(refreshHome: {
            attempts += 1
            return attempts == 1 ? self.unavailable : self.fresh()
        })
        await viewModel.refresh()

        await viewModel.refresh()

        #expect(viewModel.uiState.favorites.map(\.name) == ["Olympic 1 neu"])
    }

    private func finite<T>(_ values: [T]) -> AsyncStream<T> {
        AsyncStream { continuation in
            values.forEach { continuation.yield($0) }
            continuation.finish()
        }
    }
}
