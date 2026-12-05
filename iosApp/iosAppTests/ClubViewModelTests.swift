import Shared
import Testing

@testable import MobTT

@MainActor
struct ClubViewModelTests {
    private let club = Club(id: "1", name: "Nussdorf TTC", associationId: "w")
    private let association = Association(id: "w", name: "WTTV", code: "WTTV")

    @Test func dataUnavailableShowsTheErrorState() async {
        let viewModel = makeSpecificViewModel { _ in unavailable }

        await viewModel.observe()

        #expect(viewModel.uiState == .error)
    }

    @Test func noConnectionShowsTheErrorAndOneSnackbarAndEvent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeSpecificViewModel(analytics: analytics, snackbar: snackbar) { _ in noConnection }

        await viewModel.observe()

        #expect(viewModel.uiState == .error)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" } == [LoggedEvent("no_connection_shown", ["screen": "club"])])
    }

    @Test func aFailureThatIsNotNoConnectionShowsNoSnackbar() async {
        let snackbar = SnackbarController()
        let viewModel = makeSpecificViewModel(snackbar: snackbar) { _ in unavailable }

        await viewModel.observe()

        #expect(viewModel.uiState == .error)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func theSnackbarRetryAsksTheRouteToObserveAgain() async {
        let snackbar = SnackbarController()
        let viewModel = makeSpecificViewModel(snackbar: snackbar) { _ in noConnection }
        await viewModel.observe()

        snackbar.performAction()

        #expect(viewModel.retryCount == 1)
    }

    @Test func clubWithoutTeamsIsContentNotAnError() async {
        let overview = ClubOverview(club: club, association: association, teams: [], players: [])
        let viewModel = makeSpecificViewModel { _ in DataResultSuccess(value: overview) }

        await viewModel.observe()

        #expect(viewModel.uiState == .content(ClubOverviewUi(clubName: "Nussdorf TTC", associationName: "WTTV", teams: [])))
    }

    @Test func unknownClubShowsTheErrorState() async {
        let viewModel = makeSpecificViewModel { _ in DataResultSuccess<ClubOverview>(value: nil) }

        await viewModel.observe()

        #expect(viewModel.uiState == .error)
    }

    @Test func retryRestartsObservationAndSuccessClearsTheError() async {
        var failures = 1
        let overview = ClubOverview(club: club, association: association, teams: [], players: [])
        let viewModel = makeSpecificViewModel { _ in
            if failures > 0 {
                failures -= 1
                return unavailable
            }
            return DataResultSuccess(value: overview)
        }

        await viewModel.observe()
        #expect(viewModel.uiState == .error)

        viewModel.onAction(.retryClicked)
        #expect(viewModel.retryCount == 1)
        await viewModel.observe()

        #expect(viewModel.uiState == .content(ClubOverviewUi(clubName: "Nussdorf TTC", associationName: "WTTV", teams: [])))
    }

    @Test func myClubLoadsTheClubOfTheChosenPlayer() async {
        let context = UserContextMyPlayer(player: Player(id: "p1", name: "Anna Gruber", clubId: "1"), club: club, association: association)
        var requested: [String] = []
        let viewModel = makeMineViewModel(contexts: [DataResultSuccess(value: context)]) { id in
            requested.append(id)
            return DataResultSuccess(value: ClubOverview(club: club, association: association, teams: [], players: []))
        }

        await viewModel.observe()
        await waitUntil { viewModel.uiState != .loading }

        #expect(requested == ["1"])
        #expect(viewModel.uiState == .content(ClubOverviewUi(clubName: "Nussdorf TTC", associationName: "WTTV", teams: [])))
    }

    @Test func myClubWithNothingChosenShowsThePromptToChoose() async {
        let viewModel = makeMineViewModel(contexts: [DataResultSuccess(value: UserContextNone.shared)])

        await viewModel.observe()

        #expect(viewModel.uiState == .noClub)
    }

    @Test func myClubWithUnavailableUserContextShowsTheErrorNotThePrompt() async {
        let viewModel = makeMineViewModel(contexts: [unavailable])

        await viewModel.observe()

        #expect(viewModel.uiState == .error)
    }

    @Test func myClubFollowsAChangedSelection() async {
        let context = UserContextMyClub(club: club, association: association)
        let viewModel = makeMineViewModel(contexts: [DataResultSuccess(value: context), DataResultSuccess(value: UserContextNone.shared)])

        await viewModel.observe()

        #expect(viewModel.uiState == .noClub)
    }

    @Test func aClubThatIsNotFavoriteShowsAsNotFavorite() async {
        let viewModel = makeSpecificViewModel(favorites: [[FavoriteTeam(id: "1") as AnyHashable]]) { _ in success }

        await viewModel.observe()

        #expect(viewModel.uiState == .content(ClubOverviewUi(clubName: "Nussdorf TTC", associationName: "WTTV", teams: [])))
    }

    @Test func aFavoriteClubShowsAsFavorite() async {
        let viewModel = makeSpecificViewModel(favorites: [[FavoriteClub(id: "1") as AnyHashable]]) { _ in success }

        await viewModel.observe()

        #expect(viewModel.uiState == .content(ClubOverviewUi(clubName: "Nussdorf TTC", associationName: "WTTV", teams: [], isFavorite: true)))
    }

    @Test func theStarFollowsChangesToTheFavorites() async {
        let club = FavoriteClub(id: "1") as AnyHashable
        let viewModel = makeSpecificViewModel(favorites: [[], [club]]) { _ in success }
        await viewModel.observe()
        #expect(viewModel.uiState == .content(ClubOverviewUi(clubName: "Nussdorf TTC", associationName: "WTTV", teams: [], isFavorite: true)))

        let removed = makeSpecificViewModel(favorites: [[club], []]) { _ in success }
        await removed.observe()
        #expect(removed.uiState == .content(ClubOverviewUi(clubName: "Nussdorf TTC", associationName: "WTTV", teams: [])))
    }

    @Test func tappingTheStarOfAClubThatIsNotFavoriteAddsIt() async {
        var added: [Favorite] = []
        let viewModel = makeSpecificViewModel(addFavorite: { added.append($0) }) { _ in success }
        await viewModel.observe()

        viewModel.onAction(.favoriteClicked)
        await waitUntil { !added.isEmpty }

        #expect(added.compactMap { ($0 as? FavoriteClub)?.id } == ["1"])
    }

    @Test func tappingTheStarOfAFavoriteClubRemovesIt() async {
        var removed: [Favorite] = []
        let viewModel = makeSpecificViewModel(
            favorites: [[FavoriteClub(id: "1") as AnyHashable]],
            removeFavorite: { removed.append($0) }
        ) { _ in success }
        await viewModel.observe()

        viewModel.onAction(.favoriteClicked)
        await waitUntil { !removed.isEmpty }

        #expect(removed.compactMap { ($0 as? FavoriteClub)?.id } == ["1"])
    }

    @Test func tappingTheStarWithoutContentChangesNothing() async {
        var changes = 0
        let viewModel = makeSpecificViewModel(addFavorite: { _ in changes += 1 }, removeFavorite: { _ in changes += 1 }) { _ in unavailable }
        await viewModel.observe()

        viewModel.onAction(.favoriteClicked)
        for _ in 0..<20 { await Task.yield() }

        #expect(changes == 0)
    }

    @Test func reportsTheScreenViewTheDetailsOpenedAndTheFavorite() async {
        let analytics = RecordingAnalyticsTracker()
        let overview = ClubOverview(club: club, association: association, teams: [], players: [])
        let viewModel = makeSpecificViewModel(analytics: analytics) { _ in DataResultSuccess(value: overview) }
        await viewModel.observe()

        viewModel.screenShown()
        viewModel.onAction(.teamClicked(teamId: "t1"))
        viewModel.onAction(.favoriteClicked)
        await waitUntil { analytics.events.count == 3 }

        #expect(analytics.events == [
            LoggedEvent("screen_view", ["firebase_screen": "club", "firebase_screen_class": "club"]),
            LoggedEvent("detail_opened", ["kind": "team", "id": "t1", "from": "club"]),
            LoggedEvent("favorite_toggled", ["kind": "club", "id": "1", "enabled": "true"]),
        ])
    }

    // MARK: Refresh

    private func overview(named name: String) -> DataResult {
        DataResultSuccess(value: ClubOverview(club: Club(id: "1", name: name, associationId: "w"), association: association, teams: [], players: []))
    }

    private func content(_ viewModel: ClubViewModel) -> ClubOverviewUi? {
        if case .content(let overview) = viewModel.uiState { overview } else { nil }
    }

    private func pulls(_ analytics: RecordingAnalyticsTracker) -> [LoggedEvent] {
        analytics.events.filter { $0.name == "pull_to_refresh" }
    }

    @Test func aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = makeSpecificViewModel(analytics: analytics, snackbar: snackbar, refreshOverview: { _ in
            for await _ in gate { break }
            return self.overview(named: "Nussdorf TTC Linz")
        }) { _ in success }
        await viewModel.observe()

        let pull = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }

        #expect(content(viewModel)?.isRefreshing == true)
        #expect(content(viewModel)?.clubName == "Nussdorf TTC")
        open.yield()
        await pull.value

        #expect(content(viewModel)?.isRefreshing == false)
        #expect(content(viewModel)?.clubName == "Nussdorf TTC Linz")
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "club", "result": "success"])])
        #expect(snackbar.messages.isEmpty)
    }

    @Test func aPullAsksForTheShownClub() async {
        var refreshed: [String] = []
        let viewModel = makeSpecificViewModel(refreshOverview: { id in
            refreshed.append(id)
            return self.overview(named: "Nussdorf TTC Linz")
        }) { _ in success }
        await viewModel.observe()

        await viewModel.refresh()

        #expect(refreshed == ["1"])
    }

    @Test func aPullKeepsTheFavoriteStar() async {
        let viewModel = makeSpecificViewModel(
            favorites: [[FavoriteClub(id: "1") as AnyHashable]],
            refreshOverview: { _ in self.overview(named: "Nussdorf TTC Linz") }
        ) { _ in success }
        await viewModel.observe()

        await viewModel.refresh()

        #expect(content(viewModel)?.isFavorite == true)
        #expect(content(viewModel)?.clubName == "Nussdorf TTC Linz")
    }

    @Test func aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let viewModel = makeSpecificViewModel(analytics: analytics, snackbar: snackbar, refreshOverview: { _ in self.noConnection }) { _ in success }
        await viewModel.observe()
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "club", "result": "failure"])])
    }

    @Test func aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let viewModel = makeSpecificViewModel(analytics: analytics, snackbar: snackbar, refreshOverview: { _ in self.unavailable }) { _ in success }
        await viewModel.observe()
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.refreshFailed()])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.isEmpty)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "club", "result": "failure"])])
    }

    @Test func aClubThatIsNoLongerKnownIsAFailedPullNotAnEmptyScreen() async {
        let snackbar = SnackbarController()
        let viewModel = makeSpecificViewModel(snackbar: snackbar, refreshOverview: { _ in DataResultSuccess<ClubOverview>(value: nil) }) { _ in success }
        await viewModel.observe()
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.refreshFailed()])
    }

    @Test func aFailedPullCanBePulledAgainAtOnce() async {
        var attempts = 0
        let viewModel = makeSpecificViewModel(refreshOverview: { _ in
            attempts += 1
            return attempts == 1 ? self.noConnection : self.overview(named: "Nussdorf TTC Linz")
        }) { _ in success }
        await viewModel.observe()
        await viewModel.refresh()

        await viewModel.refresh()

        #expect(content(viewModel)?.clubName == "Nussdorf TTC Linz")
        #expect(content(viewModel)?.isRefreshing == false)
    }

    @Test func theOfflineSnackbarOfAPullPullsAgain() async {
        let snackbar = SnackbarController()
        var attempts = 0
        let viewModel = makeSpecificViewModel(snackbar: snackbar, refreshOverview: { _ in
            attempts += 1
            return attempts == 1 ? self.noConnection : self.overview(named: "Nussdorf TTC Linz")
        }) { _ in success }
        await viewModel.observe()
        await viewModel.refresh()

        snackbar.messages.first?.onAction?()
        await waitUntil { content(viewModel)?.clubName == "Nussdorf TTC Linz" }

        #expect(content(viewModel)?.clubName == "Nussdorf TTC Linz")
    }

    @Test func aPullWhileLoadingDoesNothing() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let (gate, _) = AsyncStream<Void>.makeStream()
        let viewModel = makeSpecificViewModel(analytics: analytics, refreshOverview: { _ in
            refreshes += 1
            return self.success
        }) { _ in
            for await _ in gate { break }
            return success
        }
        let observing = Task { await viewModel.observe() }
        for _ in 0..<20 { await Task.yield() }
        #expect(viewModel.uiState == .loading)

        await viewModel.refresh()
        observing.cancel()

        #expect(refreshes == 0)
        #expect(pulls(analytics).isEmpty)
    }

    @Test func aPullOnTheErrorScreenDoesNothing() async {
        var refreshes = 0
        let snackbar = SnackbarController()
        let viewModel = makeSpecificViewModel(snackbar: snackbar, refreshOverview: { _ in
            refreshes += 1
            return self.success
        }) { _ in unavailable }
        await viewModel.observe()

        await viewModel.refresh()

        #expect(viewModel.uiState == .error)
        #expect(refreshes == 0)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func aPullOnThePromptToChooseDoesNothing() async {
        var refreshes = 0
        let viewModel = makeMineViewModel(contexts: [DataResultSuccess(value: UserContextNone.shared)], refreshOverview: { _ in
            refreshes += 1
            return self.success
        })
        await viewModel.observe()

        await viewModel.refresh()

        #expect(viewModel.uiState == .noClub)
        #expect(refreshes == 0)
    }

    @Test func aSecondPullWhileOneRunsIsIgnored() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = makeSpecificViewModel(analytics: analytics, refreshOverview: { _ in
            refreshes += 1
            for await _ in gate { break }
            return self.overview(named: "Nussdorf TTC Linz")
        }) { _ in success }
        await viewModel.observe()

        let first = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }
        await viewModel.refresh()
        open.yield()
        await first.value

        #expect(refreshes == 1)
        #expect(pulls(analytics).count == 1)
    }

    private func makeMineViewModel(
        contexts: [DataResult],
        refreshOverview: @escaping (String) async throws -> DataResult = { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) },
        loadOverview: @escaping (String) async throws -> DataResult = { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }
    ) -> ClubViewModel {
        ClubViewModel(
            source: .mine,
            observeUserContext: AsyncStream { continuation in
                contexts.forEach { continuation.yield($0) }
                continuation.finish()
            },
            loadOverview: loadOverview,
            refreshOverview: refreshOverview,
            observeFavorites: finite([]),
            addFavorite: { _ in },
            removeFavorite: { _ in }
        )
    }

    private func makeSpecificViewModel(
        favorites: [Set<AnyHashable>] = [],
        addFavorite: @escaping (Favorite) async throws -> Void = { _ in },
        removeFavorite: @escaping (Favorite) async throws -> Void = { _ in },
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker(),
        snackbar: SnackbarController? = nil,
        refreshOverview: @escaping (String) async throws -> DataResult = { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) },
        loadOverview: @escaping (String) async throws -> DataResult
    ) -> ClubViewModel {
        ClubViewModel(
            source: .specific(clubId: "1"),
            loadOverview: loadOverview,
            refreshOverview: refreshOverview,
            observeFavorites: finite(favorites),
            addFavorite: addFavorite,
            removeFavorite: removeFavorite,
            snackbar: snackbar ?? SnackbarController(),
            analytics: analytics
        )
    }

    private func finite<T>(_ values: [T]) -> AsyncStream<T> {
        AsyncStream { continuation in
            values.forEach { continuation.yield($0) }
            continuation.finish()
        }
    }

    private func waitUntil(_ condition: () -> Bool) async {
        for _ in 0..<100 where !condition() {
            await Task.yield()
        }
    }

    private var success: DataResult {
        DataResultSuccess(value: ClubOverview(club: club, association: association, teams: [], players: []))
    }

    private var noConnection: DataResult { DataResultNoConnection(error: NoConnection(message: "offline", cause: nil)) }

    private var unavailable: DataResult { DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }
}
