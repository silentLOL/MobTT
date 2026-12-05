import Shared
import Testing

@testable import MobTT

@MainActor
struct HomeViewModelSelectionTests {
    private let club = Club(id: "c1", name: "Nussdorf TTC", associationId: "w")
    private let association = Association(id: "w", name: "WTTV", code: "WTTV")

    @Test func chosenPlayerShowsTheirClubAndAssociation() async {
        let context = UserContextMyPlayer(player: Player(id: "p1", name: "Anna Gruber", clubId: "c1"), club: club, association: association)
        let viewModel = makeViewModel(userContext: [DataResultSuccess(value: context)])

        await viewModel.observe()

        #expect(viewModel.uiState.selection == .player(name: "Anna Gruber", clubName: "Nussdorf TTC", associationName: "WTTV", playerId: "p1"))
    }

    @Test func chosenClubShowsItsAssociation() async {
        let context = UserContextMyClub(club: club, association: association)
        let viewModel = makeViewModel(userContext: [DataResultSuccess(value: context)])

        await viewModel.observe()

        #expect(viewModel.uiState.selection == .club(name: "Nussdorf TTC", associationName: "WTTV", clubId: "c1"))
    }

    @Test func noConnectionShowsOneSnackbarWithoutAnActionAndOneEvent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(userContext: [offline, offline], analytics: analytics, snackbar: snackbar)

        await viewModel.observe()

        #expect(viewModel.uiState.selection == .unavailable)
        #expect(snackbar.messages == [.noConnection()])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" } == [LoggedEvent("no_connection_shown", ["screen": "home"])])
    }

    @Test func aFailureThatIsNotNoConnectionShowsNoSnackbar() async {
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(userContext: [DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil))], snackbar: snackbar)

        await viewModel.observe()

        #expect(viewModel.uiState.selection == .unavailable)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func nothingChosenShowsThePromptToChoose() async {
        let viewModel = makeViewModel(userContext: [DataResultSuccess(value: UserContextNone.shared)])

        await viewModel.observe()

        #expect(viewModel.uiState.selection == .none)
    }

    @Test func theChoosePromptAsksPlayerOrClubAndDismissingClosesIt() {
        let viewModel = makeViewModel()

        viewModel.onAction(.chooseClicked)
        #expect(viewModel.uiState.isChoosingHero)

        viewModel.onAction(.chooseDismissed)
        #expect(!viewModel.uiState.isChoosingHero)
    }

    @Test func choosingPlayerOrClubClosesThePromptAndOpensTheMatchingFlow() async {
        let viewModel = makeViewModel()
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.chooseClicked)
        viewModel.onAction(.choosePlayerClicked)
        #expect(!viewModel.uiState.isChoosingHero)
        viewModel.onAction(.chooseClicked)
        viewModel.onAction(.chooseClubClicked)

        guard case .chooseMyPlayer? = await events.next() else { Issue.record("expected chooseMyPlayer"); return }
        guard case .chooseMyClub? = await events.next() else { Issue.record("expected chooseMyClub"); return }
    }

    @Test func actionsEmitTheMatchingEvents() async {
        let viewModel = makeViewModel()
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.favoriteClubClicked(id: "c1"))
        viewModel.onAction(.favoriteTeamClicked(id: "t1"))
        viewModel.onAction(.favoritePlayerClicked(id: "p1"))
        viewModel.onAction(.heroPlayerClicked(id: "p1"))
        viewModel.onAction(.heroClubClicked(id: "c1"))

        guard case .openClub(let clubId)? = await events.next() else { Issue.record("expected openClub"); return }
        #expect(clubId == "c1")
        guard case .openTeam(let teamId)? = await events.next() else { Issue.record("expected openTeam"); return }
        #expect(teamId == "t1")
        guard case .openPlayer(let playerId)? = await events.next() else { Issue.record("expected openPlayer"); return }
        #expect(playerId == "p1")
        guard case .openPlayer(let heroPlayerId)? = await events.next() else { Issue.record("expected openPlayer for the hero"); return }
        #expect(heroPlayerId == "p1")
        guard case .openClub(let heroClubId)? = await events.next() else { Issue.record("expected openClub for the hero"); return }
        #expect(heroClubId == "c1")
    }

    private func makeViewModel(
        userContext: [DataResult] = [DataResultSuccess(value: UserContextNone.shared)],
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker(),
        snackbar: SnackbarController? = nil
    ) -> HomeViewModel {
        HomeViewModel(
            observeUserContext: finite(userContext),
            observeHomeFavorites: finite([DataResult]()),
            observeFavorites: finite([Set<AnyHashable>()]),
            loadNextFixture: { _ in noNextFixture },
            addFavorite: { _ in },
            removeFavorite: { _ in },
            playerLoaders: PlayerDrillDownFixtures().loaders,
            searchClubs: { _ in .loaded([]) },
            snackbar: snackbar ?? SnackbarController(),
            analytics: analytics
        )
    }

    private var offline: DataResult { DataResultNoConnection(error: NoConnection(message: "offline", cause: nil)) }

    private func finite<T>(_ values: [T]) -> AsyncStream<T> {
        AsyncStream { continuation in
            values.forEach { continuation.yield($0) }
            continuation.finish()
        }
    }
}
