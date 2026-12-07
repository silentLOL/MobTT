import Foundation
import Shared
import Testing

@testable import MobTT

@MainActor
struct LeagueTabViewModelTests {
    private let anna = Player(id: "p1", name: "Anna", clubId: "c1")

    @Test func withoutMyPlayerTheTabAsksToChooseOne() async {
        let viewModel = makeViewModel([DataResultSuccess(value: MyTeamsNoMyPlayer.shared)])

        await viewModel.observe()

        #expect(viewModel.uiState == .noMyPlayer)
    }

    @Test func oneTeamOpensItsLeagueWithTheTeamHighlighted() async {
        let viewModel = makeViewModel([found([teamDetail("t1", leagueId: "l1")])])

        await viewModel.observe()

        #expect(viewModel.uiState == .league(leagueId: "l1", teamId: "t1"))
    }

    @Test func severalTeamsListOneCardPerTeam() async {
        let viewModel = makeViewModel([found([teamDetail("t1", leagueId: "l1"), teamDetail("t2", leagueId: "l2")])])

        await viewModel.observe()

        guard case .teams(let cards, _) = viewModel.uiState else {
            Issue.record("Expected Team cards")
            return
        }
        #expect(cards.map(\.teamId) == ["t1", "t2"])
        #expect(cards.map(\.league.id) == ["l1", "l2"])
        #expect(cards.map(\.teamName) == ["Olympic t1", "Olympic t2"])
    }

    @Test func twoTeamsInTheSameLeagueGiveTwoCards() async {
        let viewModel = makeViewModel([found([teamDetail("t1", leagueId: "l1"), teamDetail("t2", leagueId: "l1")])])

        await viewModel.observe()

        guard case .teams(let cards, _) = viewModel.uiState else {
            Issue.record("Expected Team cards")
            return
        }
        #expect(cards.map(\.league.id) == ["l1", "l1"])
    }

    @Test func tappingACardOpensItsLeagueWithTheTeamAndReportsIt() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel([], analytics: analytics)
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.teamCardClicked(leagueId: "l2", teamId: "t2"))

        guard case .openLeague(let leagueId, let teamId) = await iterator.next() else {
            Issue.record("Expected an openLeague event")
            return
        }
        #expect(leagueId == "l2")
        #expect(teamId == "t2")
        #expect(analytics.events == [LoggedEvent("detail_opened", ["kind": "league", "id": "l2", "from": "league"])])
    }

    @Test func noLineupNamingMyPlayerSaysNoTeamWasFound() async {
        let viewModel = makeViewModel([found([])])

        await viewModel.observe()

        #expect(viewModel.uiState == .noTeam(playerId: "p1", playerName: "Anna"))
    }

    @Test func theTabFollowsAChangeOfMyPlayer() async {
        let viewModel = makeViewModel([found([teamDetail("t1", leagueId: "l1")]), DataResultSuccess(value: MyTeamsNoMyPlayer.shared)])

        await viewModel.observe()

        #expect(viewModel.uiState == .noMyPlayer)
    }

    @Test func theTabKeepsFollowingMyPlayerAfterXttvCouldNotAnswer() async {
        let viewModel = makeViewModel([DataResultSuccess(value: MyTeamsUnavailable.shared), found([teamDetail("t2", leagueId: "l2")])])

        await viewModel.observe()

        #expect(viewModel.uiState == .league(leagueId: "l2", teamId: "t2"))
    }

    @Test func noConnectionShowsTheErrorAndOneSnackbarAndEvent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel([DataResultSuccess(value: MyTeamsNoConnection.shared)], analytics: analytics, snackbar: snackbar)

        await viewModel.observe()

        #expect(viewModel.uiState == .unavailable)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" } == [LoggedEvent("no_connection_shown", ["screen": "league"])])
    }

    @Test func aFailureThatIsNotNoConnectionShowsNoSnackbar() async {
        let snackbar = SnackbarController()
        let viewModel = makeViewModel([DataResultSuccess(value: MyTeamsUnavailable.shared)], snackbar: snackbar)

        await viewModel.observe()

        #expect(viewModel.uiState == .unavailable)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func theSnackbarRetryAsksTheRouteToObserveAgain() async {
        let snackbar = SnackbarController()
        let viewModel = makeViewModel([DataResultSuccess(value: MyTeamsNoConnection.shared)], snackbar: snackbar)
        await viewModel.observe()

        snackbar.performAction()

        #expect(viewModel.retryCount == 1)
    }

    @Test func myTeamsXttvCannotAnswerForShowTheError() async {
        let viewModel = makeViewModel([DataResultSuccess(value: MyTeamsUnavailable.shared)])

        await viewModel.observe()

        #expect(viewModel.uiState == .unavailable)
    }

    @Test func unavailableDataShowsAnErrorAndRetryRestarts() async {
        let viewModel = makeViewModel([DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil))])

        await viewModel.observe()
        #expect(viewModel.uiState == .unavailable)

        viewModel.onAction(.retryClicked)
        #expect(viewModel.retryCount == 1)
    }

    @Test func theEmptyStateButtonOpensThePlayerPicker() async {
        let viewModel = makeViewModel([])
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.choosePlayerClicked)

        guard case .openChoosePlayer = await iterator.next() else {
            Issue.record("Expected an openChoosePlayer event")
            return
        }
    }

    @Test func theNoTeamLinkOpensMyPlayer() async {
        let viewModel = makeViewModel([])
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.myPlayerClicked(playerId: "p1"))

        guard case .openPlayer(let playerId) = await iterator.next() else {
            Issue.record("Expected an openPlayer event")
            return
        }
        #expect(playerId == "p1")
    }

    @Test func reportsTheScreenView() {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel([], analytics: analytics)

        viewModel.screenShown()

        #expect(analytics.events == [LoggedEvent("screen_view", ["firebase_screen": "league", "firebase_screen_class": "league"])])
    }

    // MARK: Refresh

    private var noConnection: DataResult { DataResultNoConnection(error: NoConnection(message: "offline", cause: nil)) }
    private var unavailable: DataResult { DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

    private func pulls(_ analytics: RecordingAnalyticsTracker) -> [LoggedEvent] {
        analytics.events.filter { $0.name == "pull_to_refresh" }
    }

    private func twoTeams() -> DataResult { found([teamDetail("t1", leagueId: "l1"), teamDetail("t2", leagueId: "l2")]) }

    private func threeTeams() -> DataResult { found([teamDetail("t1", leagueId: "l1"), teamDetail("t2", leagueId: "l2"), teamDetail("t3", leagueId: "l1")]) }

    private func teamIds(_ viewModel: LeagueTabViewModel) -> [String]? {
        guard case .teams(let cards, _) = viewModel.uiState else { return nil }
        return cards.map(\.teamId)
    }

    private func isRefreshing(_ viewModel: LeagueTabViewModel) -> Bool? {
        guard case .teams(_, let refreshing) = viewModel.uiState else { return nil }
        return refreshing
    }

    @Test func aPullKeepsTheCardsRaisesThenClearsTheRefreshingFlagAndReportsSuccess() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = makeViewModel([twoTeams()], refreshMyTeams: {
            for await _ in gate { break }
            return self.threeTeams()
        }, analytics: analytics, snackbar: snackbar)
        await viewModel.observe()

        let pull = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }

        #expect(isRefreshing(viewModel) == true)
        #expect(teamIds(viewModel) == ["t1", "t2"])
        open.yield()
        await pull.value

        #expect(isRefreshing(viewModel) == false)
        #expect(teamIds(viewModel) == ["t1", "t2", "t3"])
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "league", "result": "success"])])
        #expect(snackbar.messages.isEmpty)
    }

    @Test func aPullThatLeavesOneTeamShowsItsLeague() async {
        let viewModel = makeViewModel([twoTeams()], refreshMyTeams: { self.found([self.teamDetail("t1", leagueId: "l1")]) })
        await viewModel.observe()

        await viewModel.refresh()

        #expect(viewModel.uiState == .league(leagueId: "l1", teamId: "t1"))
    }

    @Test func aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheCards() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let viewModel = makeViewModel([twoTeams()], refreshMyTeams: { self.noConnection }, analytics: analytics, snackbar: snackbar)
        await viewModel.observe()
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "league", "result": "failure"])])
    }

    @Test func aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheCards() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let viewModel = makeViewModel([twoTeams()], refreshMyTeams: { self.unavailable }, analytics: analytics, snackbar: snackbar)
        await viewModel.observe()
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.refreshFailed()])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.isEmpty)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "league", "result": "failure"])])
    }

    @Test func aFailedPullCanBePulledAgainAtOnce() async {
        var attempts = 0
        let viewModel = makeViewModel([twoTeams()], refreshMyTeams: {
            attempts += 1
            return attempts == 1 ? self.noConnection : self.threeTeams()
        })
        await viewModel.observe()
        await viewModel.refresh()

        await viewModel.refresh()

        #expect(teamIds(viewModel) == ["t1", "t2", "t3"])
        #expect(isRefreshing(viewModel) == false)
    }

    @Test func theOfflineSnackbarOfAPullPullsAgain() async {
        let snackbar = SnackbarController()
        var attempts = 0
        let viewModel = makeViewModel([twoTeams()], refreshMyTeams: {
            attempts += 1
            return attempts == 1 ? self.noConnection : self.threeTeams()
        }, snackbar: snackbar)
        await viewModel.observe()
        await viewModel.refresh()

        snackbar.messages.first?.onAction?()
        await waitUntil { teamIds(viewModel) == ["t1", "t2", "t3"] }

        #expect(teamIds(viewModel) == ["t1", "t2", "t3"])
    }

    @Test func aPullOnTheStatesThatAreNotCardsDoesNothing() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let states: [(DataResult, LeagueTabUiState)] = [
            (DataResultSuccess(value: MyTeamsNoMyPlayer.shared), .noMyPlayer),
            (found([]), .noTeam(playerId: "p1", playerName: "Anna")),
            (found([teamDetail("t1", leagueId: "l1")]), .league(leagueId: "l1", teamId: "t1")),
            (DataResultSuccess(value: MyTeamsUnavailable.shared), .unavailable),
        ]
        for (result, expected) in states {
            let viewModel = makeViewModel([result], refreshMyTeams: { refreshes += 1; return self.threeTeams() }, analytics: analytics, snackbar: snackbar)
            await viewModel.observe()

            await viewModel.refresh()

            #expect(viewModel.uiState == expected)
        }

        #expect(refreshes == 0)
        #expect(pulls(analytics).isEmpty)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func aPullWhileLoadingDoesNothing() async {
        var refreshes = 0
        let viewModel = makeViewModel([], refreshMyTeams: { refreshes += 1; return self.threeTeams() })

        await viewModel.refresh()

        #expect(viewModel.uiState == .loading)
        #expect(refreshes == 0)
    }

    @Test func aSecondPullWhileOneRunsIsIgnored() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = makeViewModel([twoTeams()], refreshMyTeams: {
            refreshes += 1
            for await _ in gate { break }
            return self.threeTeams()
        }, analytics: analytics)
        await viewModel.observe()

        let first = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }
        await viewModel.refresh()
        open.yield()
        await first.value

        #expect(refreshes == 1)
        #expect(pulls(analytics).count == 1)
    }

    private func found(_ teams: [TeamDetail]) -> DataResult {
        DataResultSuccess(value: MyTeamsFound(player: anna, teams: teams))
    }

    private func teamDetail(_ teamId: String, leagueId: String) -> TeamDetail {
        TeamDetail(
            team: Team(id: teamId, name: "Olympic \(teamId)", clubId: "c1", leagueId: leagueId),
            clubName: "TTC Olympic",
            league: League(id: leagueId, name: "Liga"),
            standing: nil,
            nextFixture: NextFixtureFreeWeek.shared,
            lineup: []
        )
    }

    private func makeViewModel(
        _ results: [DataResult],
        refreshMyTeams: @escaping () async throws -> DataResult = { DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) },
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker(),
        snackbar: SnackbarController? = nil
    ) -> LeagueTabViewModel {
        LeagueTabViewModel(
            observeMyTeams: {
                AsyncStream { continuation in
                    results.forEach { continuation.yield($0) }
                    continuation.finish()
                }
            },
            refreshMyTeams: refreshMyTeams,
            snackbar: snackbar ?? SnackbarController(),
            analytics: analytics
        )
    }
}
