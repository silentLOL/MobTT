import Shared
import Testing

@testable import MobTT

@MainActor
struct TeamDetailViewModelTests {
    @Test func dataUnavailableShowsTheErrorState() async {
        let viewModel = makeViewModel { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

        viewModel.loadIfNeeded()
        await settle(viewModel)

        #expect(viewModel.uiState == .error)
    }

    @Test func noConnectionShowsTheErrorAndOneSnackbarAndEvent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, snackbar: snackbar) { _ in self.noConnection }

        viewModel.loadIfNeeded()
        await settle(viewModel)

        #expect(viewModel.uiState == .error)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" } == [LoggedEvent("no_connection_shown", ["screen": "team_detail"])])
    }

    @Test func aFailureThatIsNotNoConnectionShowsNoSnackbar() async {
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(snackbar: snackbar) { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

        viewModel.loadIfNeeded()
        await settle(viewModel)

        #expect(viewModel.uiState == .error)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func theSnackbarRetryReloads() async {
        var offline = true
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(snackbar: snackbar) { _ in offline ? self.noConnection : self.success }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        offline = false
        snackbar.performAction()
        for _ in 0..<100 where viewModel.uiState == .error || viewModel.uiState == .loading {
            await Task.yield()
        }

        #expect(viewModel.uiState != .error)
        #expect(viewModel.uiState != .loading)
    }

    @Test func aRetryThatFailsAgainWhileTheSnackbarIsUpAddsNoSecondOne() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, snackbar: snackbar) { _ in self.noConnection }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        viewModel.onAction(.retryClicked)
        await settle(viewModel)

        #expect(snackbar.messages.count == 1)
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
    }

    @Test func retryLoadsAgain() async {
        var calls = 0
        let viewModel = makeViewModel { _ in
            calls += 1
            return DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil))
        }

        viewModel.loadIfNeeded()
        await settle(viewModel)
        viewModel.onAction(.retryClicked)
        for _ in 0..<100 where calls < 2 {
            await Task.yield()
        }
        await settle(viewModel)

        #expect(calls == 2)
        #expect(viewModel.uiState == .error)
    }

    @Test func aTeamThatIsNotFavoriteShowsAsNotFavorite() async {
        let viewModel = makeViewModel(favorites: [[FavoriteClub(id: "7") as AnyHashable]]) { _ in success }

        viewModel.loadIfNeeded()
        await viewModel.observe()
        await settle(viewModel)

        #expect(viewModel.uiState == .content(TeamDetailUi(teamName: "Olympic 1", clubName: "TTC Olympic", league: nil, lineup: [])))
    }

    @Test func aFavoriteTeamShowsAsFavorite() async {
        let viewModel = makeViewModel(favorites: [[FavoriteTeam(id: "7") as AnyHashable]]) { _ in success }

        viewModel.loadIfNeeded()
        await viewModel.observe()
        await settle(viewModel)

        #expect(viewModel.uiState == .content(TeamDetailUi(teamName: "Olympic 1", clubName: "TTC Olympic", league: nil, lineup: [], isFavorite: true)))
    }

    @Test func tappingTheStarOfATeamThatIsNotFavoriteAddsIt() async {
        var added: [Favorite] = []
        let viewModel = makeViewModel(addFavorite: { added.append($0) }) { _ in success }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        viewModel.onAction(.favoriteClicked)
        for _ in 0..<100 where added.isEmpty {
            await Task.yield()
        }

        #expect(added.compactMap { ($0 as? FavoriteTeam)?.id } == ["7"])
    }

    @Test func tappingTheStarOfAFavoriteTeamRemovesIt() async {
        var removed: [Favorite] = []
        let viewModel = makeViewModel(
            favorites: [[FavoriteTeam(id: "7") as AnyHashable]],
            removeFavorite: { removed.append($0) }
        ) { _ in success }
        viewModel.loadIfNeeded()
        await viewModel.observe()
        await settle(viewModel)

        viewModel.onAction(.favoriteClicked)
        for _ in 0..<100 where removed.isEmpty {
            await Task.yield()
        }

        #expect(removed.compactMap { ($0 as? FavoriteTeam)?.id } == ["7"])
    }

    @Test func tappingTheStarWithoutContentChangesNothing() async {
        var changes = 0
        let viewModel = makeViewModel(addFavorite: { _ in changes += 1 }, removeFavorite: { _ in changes += 1 }) { _ in unavailable }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        viewModel.onAction(.favoriteClicked)
        for _ in 0..<20 { await Task.yield() }

        #expect(changes == 0)
    }

    @Test func tappingTheLeagueCardSendsAnOpenLeagueEvent() async {
        let viewModel = makeViewModel { _ in success }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.leagueClicked(leagueId: "l1"))

        guard case .openLeague(let leagueId, let teamId) = await iterator.next() else {
            Issue.record("Expected an openLeague event")
            return
        }
        #expect(leagueId == "l1")
        #expect(teamId == "7")
    }

    @Test func tappingALineupPlayerRemembersItWithTheClubAndSendsAnOpenPlayerEvent() async {
        var remembered: [Player] = []
        let viewModel = makeViewModel(rememberPlayer: { remembered.append($0) }) { _ in success }
        viewModel.loadIfNeeded()
        await viewModel.observe()
        await settle(viewModel)
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.playerClicked(playerId: "p1", name: "Anna Gruber"))

        guard case .openPlayer(let playerId) = await iterator.next() else {
            Issue.record("Expected an openPlayer event")
            return
        }
        #expect(playerId == "p1")
        #expect(remembered == [Player(id: "p1", name: "Anna Gruber", clubId: "1")])
    }

    @Test func aLoadedTeamCanBeSharedOnlyWhenSharingIsOn() async {
        let on = makeViewModel(teamShareEnabled: true) { _ in success }
        let off = makeViewModel(teamShareEnabled: false) { _ in success }

        on.loadIfNeeded()
        off.loadIfNeeded()
        await settle(on)
        await settle(off)

        guard case .content(let onDetail) = on.uiState, case .content(let offDetail) = off.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(onDetail.canShare)
        #expect(!offDetail.canShare)
    }

    @Test func tappingShareLogsItAndSendsTheTeamWithItsLeagueAndPlace() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, teamShareEnabled: true) { _ in successInLeague }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.shareClicked)

        let expected = TeamShare(teamName: "Olympic 1", clubName: "TTC Olympic", leagueName: "Liga", standing: StandingUi(position: 2, played: 4, points: 5), nextFixture: nil)
        guard case .shareTeam(let share) = await events.next() else {
            Issue.record("Expected a shareTeam event")
            return
        }
        #expect(share == expected)
        #expect(analytics.events.contains(LoggedEvent("team_share_tapped", [:])))
    }

    @Test func theSharedTeamCarriesItsLinkWhenThereIsOne() async {
        let viewModel = makeViewModel(teamShareEnabled: true, linkTo: { "https://links.mobtt.example/t/\($0)" }) { _ in successInLeague }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.shareClicked)

        guard case .shareTeam(let share) = await events.next() else {
            Issue.record("Expected a shareTeam event")
            return
        }
        #expect(share.link == "https://links.mobtt.example/t/7")
    }

    @Test func tappingShareWithSharingOffOrNothingLoadedDoesNothing() async {
        let analytics = RecordingAnalyticsTracker()
        let off = makeViewModel(analytics: analytics, teamShareEnabled: false) { _ in success }
        let notLoaded = makeViewModel(analytics: analytics, teamShareEnabled: true) { _ in unavailable }
        off.loadIfNeeded()
        notLoaded.loadIfNeeded()
        await settle(off)
        await settle(notLoaded)

        off.onAction(.shareClicked)
        notLoaded.onAction(.shareClicked)

        #expect(!analytics.events.contains(LoggedEvent("team_share_tapped", [:])))
    }

    @Test func reportsTheScreenViewTheLeagueOpenedAndTheFavorite() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics) { _ in success }
        viewModel.loadIfNeeded()
        await waitUntil { viewModel.uiState != .loading }

        viewModel.screenShown()
        viewModel.onAction(.leagueClicked(leagueId: "l1"))
        viewModel.onAction(.favoriteClicked)
        await waitUntil { analytics.events.count == 3 }

        #expect(analytics.events == [
            LoggedEvent("screen_view", ["firebase_screen": "team_detail", "firebase_screen_class": "team_detail"]),
            LoggedEvent("detail_opened", ["kind": "league", "id": "l1", "from": "team_detail"]),
            LoggedEvent("favorite_toggled", ["kind": "team", "id": "7", "enabled": "true"]),
        ])
    }

    // MARK: Refresh

    private func fresh(position: Int32, lineup: [LineupPlayer] = []) -> DataResult {
        let team = Team(id: "7", name: "Olympic 1", clubId: "1", leagueId: "l1")
        return DataResultSuccess(value: TeamDetail(
            team: team,
            clubName: "TTC Olympic",
            league: League(id: "l1", name: "Liga"),
            standing: Standing(position: position, teamId: "7", teamName: "Olympic 1", played: 6, points: 9),
            nextFixture: NextFixtureFreeWeek.shared,
            lineup: lineup
        ))
    }

    private func content(_ viewModel: TeamDetailViewModel) -> TeamDetailUi? {
        if case .content(let detail) = viewModel.uiState { detail } else { nil }
    }

    private func pulls(_ analytics: RecordingAnalyticsTracker) -> [LoggedEvent] {
        analytics.events.filter { $0.name == "pull_to_refresh" }
    }

    private func loaded(_ viewModel: TeamDetailViewModel) async {
        viewModel.loadIfNeeded()
        await settle(viewModel)
    }

    @Test func aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() async {
        let analytics = RecordingAnalyticsTracker()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = makeViewModel(refreshDetail: { _ in
            for await _ in gate { break }
            return self.fresh(position: 1)
        }, analytics: analytics) { _ in self.successInLeague }
        await loaded(viewModel)

        let pull = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }

        #expect(content(viewModel)?.isRefreshing == true)
        #expect(content(viewModel)?.league?.standing?.position == 2)
        open.yield()
        await pull.value

        #expect(content(viewModel)?.isRefreshing == false)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "team_detail", "result": "success"])])
    }

    @Test func aPullReplacesTheStandingAndTheLineupWithFreshReads() async {
        let viewModel = makeViewModel(refreshDetail: { _ in self.fresh(position: 1, lineup: [LineupPlayer(playerId: "p1", name: "Anna", rcPoints: 1500, ageGroup: nil)]) }) { _ in self.successInLeague }
        await loaded(viewModel)

        await viewModel.refresh()

        #expect(content(viewModel)?.league?.standing?.position == 1)
        #expect(content(viewModel)?.lineup.map(\.name) == ["Anna"])
    }

    @Test func aPullKeepsTheFavoriteState() async {
        let viewModel = makeViewModel(favorites: [[FavoriteTeam(id: "7") as AnyHashable]], refreshDetail: { _ in self.fresh(position: 1) }) { _ in self.successInLeague }
        await loaded(viewModel)
        await viewModel.observe()

        await viewModel.refresh()

        #expect(content(viewModel)?.isFavorite == true)
    }

    @Test func aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(refreshDetail: { _ in self.noConnection }, analytics: analytics, snackbar: snackbar) { _ in self.successInLeague }
        await loaded(viewModel)
        let before = content(viewModel)

        await viewModel.refresh()

        #expect(content(viewModel) == before)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "team_detail", "result": "failure"])])
    }

    @Test func aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(refreshDetail: { _ in self.unavailable }, analytics: analytics, snackbar: snackbar) { _ in self.successInLeague }
        await loaded(viewModel)
        let before = content(viewModel)

        await viewModel.refresh()

        #expect(content(viewModel) == before)
        #expect(snackbar.messages == [.refreshFailed()])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.isEmpty)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "team_detail", "result": "failure"])])
    }

    @Test func theOfflineSnackbarOfAPullRetriesThePull() async {
        var offline = true
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(refreshDetail: { _ in offline ? self.noConnection : self.fresh(position: 1) }, snackbar: snackbar) { _ in self.successInLeague }
        await loaded(viewModel)
        await viewModel.refresh()

        offline = false
        snackbar.performAction()
        for _ in 0..<100 where content(viewModel)?.league?.standing?.position != 1 {
            await Task.yield()
        }

        #expect(content(viewModel)?.league?.standing?.position == 1)
    }

    @Test func aPullWhileLoadingDoesNothing() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(refreshDetail: { _ in
            refreshes += 1
            return self.fresh(position: 1)
        }, analytics: analytics) { _ in self.successInLeague }

        await viewModel.refresh()

        #expect(viewModel.uiState == .loading)
        #expect(refreshes == 0)
        #expect(pulls(analytics).isEmpty)
    }

    @Test func aPullOnTheErrorScreenDoesNothing() async {
        var refreshes = 0
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(refreshDetail: { _ in
            refreshes += 1
            return self.fresh(position: 1)
        }, snackbar: snackbar) { _ in self.unavailable }
        await loaded(viewModel)

        await viewModel.refresh()

        #expect(viewModel.uiState == .error)
        #expect(refreshes == 0)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func aSecondPullWhileOneRunsIsIgnored() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = makeViewModel(refreshDetail: { _ in
            refreshes += 1
            for await _ in gate { break }
            return self.fresh(position: 1)
        }, analytics: analytics) { _ in self.successInLeague }
        await loaded(viewModel)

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
        let viewModel = makeViewModel(refreshDetail: { _ in
            attempts += 1
            return attempts == 1 ? self.unavailable : self.fresh(position: 1)
        }) { _ in self.successInLeague }
        await loaded(viewModel)
        await viewModel.refresh()

        await viewModel.refresh()

        #expect(content(viewModel)?.league?.standing?.position == 1)
    }

    private func makeViewModel(
        favorites: [Set<AnyHashable>] = [],
        addFavorite: @escaping (Favorite) async throws -> Void = { _ in },
        removeFavorite: @escaping (Favorite) async throws -> Void = { _ in },
        rememberPlayer: @escaping (Player) async throws -> Void = { _ in },
        refreshDetail: @escaping (String) async throws -> DataResult = { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) },
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker(),
        snackbar: SnackbarController? = nil,
        teamShareEnabled: Bool = false,
        linkTo: @escaping (String) -> String? = { _ in nil },
        loadDetail: @escaping (String) async throws -> DataResult
    ) -> TeamDetailViewModel {
        TeamDetailViewModel(
            teamId: "7",
            loadDetail: loadDetail,
            refreshDetail: refreshDetail,
            observeFavorites: AsyncStream { continuation in
                favorites.forEach { continuation.yield($0) }
                continuation.finish()
            },
            addFavorite: addFavorite,
            removeFavorite: removeFavorite,
            rememberPlayer: rememberPlayer,
            snackbar: snackbar ?? SnackbarController(),
            teamShareEnabled: teamShareEnabled,
            linkTo: linkTo,
            analytics: analytics
        )
    }

    private var successInLeague: DataResult {
        let team = Team(id: "7", name: "Olympic 1", clubId: "1", leagueId: "l1")
        return DataResultSuccess(value: TeamDetail(
            team: team,
            clubName: "TTC Olympic",
            league: League(id: "l1", name: "Liga"),
            standing: Standing(position: 2, teamId: "7", teamName: "Olympic 1", played: 4, points: 5),
            nextFixture: NextFixtureFreeWeek.shared,
            lineup: []
        ))
    }

    private var success: DataResult {
        let team = Team(id: "7", name: "Olympic 1", clubId: "1", leagueId: "l1")
        return DataResultSuccess(value: TeamDetail(team: team, clubName: "TTC Olympic", league: nil, standing: nil, nextFixture: NextFixtureFreeWeek.shared, lineup: []))
    }

    private var noConnection: DataResult { DataResultNoConnection(error: NoConnection(message: "offline", cause: nil)) }

    private var unavailable: DataResult { DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

    private func settle(_ viewModel: TeamDetailViewModel) async {
        for _ in 0..<100 where viewModel.uiState == .loading {
            await Task.yield()
        }
    }
}
