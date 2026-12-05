import Foundation
import Shared
import Testing

@testable import MobTT

@MainActor
struct LeagueDetailViewModelTests {
    @Test func dataUnavailableShowsTheErrorState() async {
        let viewModel = makeViewModel { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

        viewModel.loadIfNeeded()
        await settle(viewModel)

        #expect(viewModel.uiState == .error)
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

    @Test func aLeagueWithoutATableIsContentNotAnError() async {
        let viewModel = makeViewModel { _ in
            DataResultSuccess(value: LeagueDetail(league: League(id: "l1", name: "Liga"), standings: []))
        }

        viewModel.loadIfNeeded()
        await settle(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.leagueName == "Liga")
        #expect(detail.standings.isEmpty)
    }

    @Test func theLeagueOpensOnTheFixturesAndLoadsNoOtherTab() async {
        var fixtureLoads = 0
        var rankingLoads = 0
        let viewModel = makeViewModel(
            loadRanking: { _ in
                rankingLoads += 1
                return DataResultSuccess(value: NSArray())
            },
            loadFixtures: { _ in
                fixtureLoads += 1
                return DataResultSuccess(value: NSArray())
            }
        ) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.selectedTab == .fixtures)
        #expect(fixtureLoads == 1)
        #expect(rankingLoads == 0)
    }

    @Test func selectingTheFixturesTabLoadsThemOnceAndKeepsThemWhenLeaving() async {
        var fixtureLoads = 0
        let viewModel = makeViewModel(loadFixtures: { _ in
            fixtureLoads += 1
            return DataResultSuccess(value: [self.fixture("mine", home: "t1", away: "t2")] as NSArray)
        }) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        await settleFixtures(viewModel)
        viewModel.onAction(.tabSelected(.standings))
        viewModel.onAction(.tabSelected(.fixtures))

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.selectedTab == .fixtures)
        #expect(detail.visibleFixtures.map(\.id) == ["mine"])
        #expect(fixtureLoads == 1)
    }

    @Test func selectingATabReportsItButTheTabItOpensOnIsNot() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, reportsScreenView: false) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        viewModel.onAction(.tabSelected(.ranking))

        #expect(analytics.events == [LoggedEvent("league_detail_tab_selected", ["tab": "ranking"])])
    }

    @Test func selectingTheTabAlreadyShownReportsNothing() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, reportsScreenView: false) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        viewModel.onAction(.tabSelected(.fixtures))

        #expect(analytics.events.isEmpty)
    }

    @Test func retryReloadsOnlyTheTabsAlreadyOpened() async {
        var fixtureLoads = 0
        var rankingLoads = 0
        let viewModel = makeViewModel(
            loadRanking: { _ in
                rankingLoads += 1
                return DataResultSuccess(value: NSArray())
            },
            loadFixtures: { _ in
                fixtureLoads += 1
                return DataResultSuccess(value: NSArray())
            }
        ) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        viewModel.onAction(.tabSelected(.fixtures))
        await settleFixtures(viewModel)

        viewModel.onAction(.retryClicked)
        for _ in 0..<200 where fixtureLoads < 2 {
            await Task.yield()
        }
        await settle(viewModel)

        #expect(fixtureLoads == 2)
        #expect(rankingLoads == 0)
    }

    @Test func noConnectionShowsTheErrorAndOneSnackbarAndEvent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, snackbar: snackbar) { _ in self.offline }

        viewModel.loadIfNeeded()
        await settle(viewModel)

        #expect(viewModel.uiState == .error)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" } == [LoggedEvent("no_connection_shown", ["screen": "league_detail"])])
    }

    @Test func aFailureThatIsNotNoConnectionShowsNoSnackbar() async {
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(snackbar: snackbar) { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

        viewModel.loadIfNeeded()
        await settle(viewModel)

        #expect(viewModel.uiState == .error)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func noConnectionOnTheFixturesAndRankingPagesShowsOneSnackbar() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(
            analytics: analytics,
            loadRanking: { _ in self.offline },
            loadFixtures: { _ in self.offline },
            snackbar: snackbar
        ) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        viewModel.onAction(.tabSelected(.fixtures))
        await settleFixtures(viewModel)
        viewModel.onAction(.tabSelected(.ranking))
        await settleRanking(viewModel)

        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
    }

    @Test func fixturesXttvCannotAnswerForLeaveTheRestOfTheLeague() async {
        let viewModel = makeViewModel(loadFixtures: { _ in
            DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil))
        }) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        viewModel.onAction(.tabSelected(.fixtures))
        await settleFixtures(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.fixtures == .unavailable)
        #expect(detail.standings.count == 2)
    }

    @Test func theTeamFilterNarrowsTheFixturesToTheHighlightedTeam() async {
        let viewModel = makeViewModel(highlightTeamId: "t1", loadFixtures: { _ in
            DataResultSuccess(value: [self.fixture("mine", home: "t1", away: "t2"), self.fixture("other", home: "t2", away: "t3")] as NSArray)
        }) { _ in
            DataResultSuccess(value: LeagueDetail(league: League(id: "l1", name: "Liga"), standings: []))
        }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        viewModel.onAction(.tabSelected(.fixtures))
        await settleFixtures(viewModel)

        viewModel.onAction(.onlyTeamFixturesToggled(true))

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.canFilterToTeam)
        #expect(detail.visibleFixtures.map(\.id) == ["mine"])
    }

    @Test func withoutAHighlightedTeamTheFilterIsNotOffered() async {
        let viewModel = makeViewModel { _ in
            DataResultSuccess(value: LeagueDetail(league: League(id: "l1", name: "Liga"), standings: []))
        }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(!detail.canFilterToTeam)
    }

    @Test func everyStandingsRowOpensItsTeamExceptTheTeamTheUserCameFrom() async {
        let viewModel = makeViewModel(highlightTeamId: "t1", openedFromTeamId: "t1") { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.standings.map(\.opensTeam) == [false, true])
    }

    @Test func aHighlightedTeamTheUserDidNotComeFromStillOpens() async {
        let viewModel = makeViewModel(highlightTeamId: "t1", openedFromTeamId: nil) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.standings.map(\.isThisTeam) == [true, false])
        #expect(detail.standings.map(\.opensTeam) == [true, true])
    }

    @Test func theRankingFollowsTheLeagueWithTeamNames() async {
        let viewModel = makeViewModel(loadRanking: { _ in
            DataResultSuccess(value: [
                PlayerRankingRow(ranked: self.ranked("p1", "Anna", rank: 1), teamName: "One"),
                PlayerRankingRow(ranked: self.ranked("p2", "Bea", rank: nil), teamName: nil),
            ] as NSArray)
        }) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        viewModel.onAction(.tabSelected(.ranking))
        await settleRanking(viewModel)

        guard case .content(let detail) = viewModel.uiState, case .loaded(let rows) = detail.ranking else {
            Issue.record("Expected a loaded ranking")
            return
        }
        #expect(rows.map(\.name) == ["Anna", "Bea"])
        #expect(rows.map(\.rank) == [1, nil])
        #expect(rows.map(\.teamName) == ["One", nil])
    }

    @Test func aRankingXttvCannotAnswerForLeavesTheRestOfTheLeague() async {
        let viewModel = makeViewModel(loadRanking: { _ in
            DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil))
        }) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        viewModel.onAction(.tabSelected(.ranking))
        await settleRanking(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.ranking == .unavailable)
        #expect(detail.standings.count == 2)
    }

    @Test func myPlayerIsMarkedInTheRanking() async {
        let context = UserContextMyPlayer(
            player: Player(id: "p1", name: "Anna", clubId: "c1"),
            club: Club(id: "c1", name: "Olympic", associationId: "a1"),
            association: Association(id: "a1", name: "WTTV", code: "WTTV")
        )
        let viewModel = makeViewModel(
            observeUserContext: AsyncStream { $0.yield(DataResultSuccess(value: context)) },
            loadRanking: { _ in DataResultSuccess(value: [PlayerRankingRow(ranked: self.ranked("p1", "Anna", rank: 1), teamName: "One")] as NSArray) }
        ) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        viewModel.onAction(.tabSelected(.ranking))
        await settleRanking(viewModel)
        for _ in 0..<100 {
            if case .content(let detail) = viewModel.uiState, detail.myPlayerId != nil { break }
            await Task.yield()
        }

        guard case .content(let detail) = viewModel.uiState, case .loaded(let rows) = detail.ranking else {
            Issue.record("Expected a loaded ranking")
            return
        }
        #expect(rows.map { detail.isMyPlayer($0.playerId) } == [true])
    }

    @Test func tappingAPlayerOpensThemAndReportsIt() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics) { _ in self.twoTeamLeague() }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.playerClicked(playerId: "p1"))

        guard case .openPlayer(let playerId) = await iterator.next() else {
            Issue.record("Expected an openPlayer event")
            return
        }
        #expect(playerId == "p1")
        #expect(analytics.events == [LoggedEvent("detail_opened", ["kind": "player", "id": "p1", "from": "league_detail"])])
    }

    @Test func aPlayerTappedInTheRankingIsSavedBeforeTheirScreenOpens() async {
        var saved: [Player] = []
        let viewModel = makeViewModel(
            rememberPlayer: { saved.append($0) },
            loadRanking: { _ in
                DataResultSuccess(value: [
                    PlayerRankingRow(ranked: self.ranked("p1", "Anna", rank: 1), teamName: "One"),
                    PlayerRankingRow(ranked: self.ranked("p2", "Bea", rank: 2), teamName: "One"),
                ] as NSArray)
            }
        ) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        viewModel.onAction(.tabSelected(.ranking))
        await settleRanking(viewModel)
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.playerClicked(playerId: "p2"))
        let event = await iterator.next()

        // The Player screen resolves the Player as soon as it opens, so they must be saved by then.
        #expect(saved.map(\.id) == ["p2"])
        #expect(saved.first?.clubId == "c1")
        #expect(event == .openPlayer(playerId: "p2"))
    }

    @Test func aTeamHighlightedFromTheLeagueTabIsMyTeam() async {
        let viewModel = makeViewModel(highlightTeamId: "t1", openedFromTeamId: nil) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.highlightIsMyTeam)
    }

    @Test func aTeamTheUserCameFromIsNotCalledMyTeam() async {
        let viewModel = makeViewModel(highlightTeamId: "t1", openedFromTeamId: "t1") { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(!detail.highlightIsMyTeam)
    }

    @Test func insideTheLeagueTabTheScreenViewIsLeftToTheTab() {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, reportsScreenView: false) { _ in self.twoTeamLeague() }

        viewModel.screenShown()

        #expect(analytics.events.isEmpty)
    }

    @Test func tappingATeamSendsAnOpenTeamEvent() async {
        let viewModel = makeViewModel { _ in
            DataResultSuccess(value: LeagueDetail(league: League(id: "l1", name: "Liga"), standings: []))
        }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.teamClicked(teamId: "t2"))

        guard case .openTeam(let teamId) = await iterator.next() else {
            Issue.record("Expected an openTeam event")
            return
        }
        #expect(teamId == "t2")
    }

    @Test func tappingTheInfoButtonSendsAnOpenFixtureEventAndReportsIt() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics) { _ in
            DataResultSuccess(value: LeagueDetail(league: League(id: "l1", name: "Liga"), standings: []))
        }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.fixtureInfoClicked(fixtureId: "f1"))

        guard case .openFixture(let fixtureId) = await iterator.next() else {
            Issue.record("Expected an openFixture event")
            return
        }
        #expect(fixtureId == "f1")
        #expect(analytics.events == [LoggedEvent("detail_opened", ["kind": "fixture", "id": "f1", "from": "league_detail"])])
    }

    @Test func theFixturesOpenOnUpcomingSoonestFirstAndPlayedShowsTheLatestResultFirst() async {
        let viewModel = await fixturesViewModel([
            fixture("p1", home: "t1", away: "t2", startsAt: 100, finished: true),
            fixture("p2", home: "t1", away: "t3", startsAt: 200, finished: true),
            fixture("u2", home: "t1", away: "t2", startsAt: 400, finished: false),
            fixture("u1", home: "t2", away: "t3", startsAt: 300, finished: false),
        ])

        #expect(detail(viewModel).shownFixtureList == .upcoming)
        #expect(detail(viewModel).visibleFixtures.map(\.id) == ["u1", "u2"])

        viewModel.onAction(.fixtureListSelected(.played))

        #expect(detail(viewModel).visibleFixtures.map(\.id) == ["p2", "p1"])
    }

    @Test func aScheduledFixtureWhoseStartHasPassedStaysUpcoming() async {
        let viewModel = await fixturesViewModel([
            fixture("late", home: "t1", away: "t2", startsAt: 1, finished: false),
            fixture("done", home: "t1", away: "t3", startsAt: 2, finished: true),
        ])

        #expect(detail(viewModel).visibleFixtures.map(\.id) == ["late"])
    }

    @Test func theFixturesOpenOnPlayedWhenNothingIsUpcoming() async {
        let viewModel = await fixturesViewModel([
            fixture("p1", home: "t1", away: "t2", startsAt: 100, finished: true),
            fixture("p2", home: "t1", away: "t3", startsAt: 200, finished: true),
        ])

        #expect(detail(viewModel).shownFixtureList == .played)
        #expect(detail(viewModel).visibleFixtures.map(\.id) == ["p2", "p1"])
    }

    @Test func aChoiceTheUserMadeIsNotOverriddenByTheDefault() async {
        let viewModel = await fixturesViewModel([
            fixture("p1", home: "t1", away: "t2", startsAt: 100, finished: true),
        ])

        viewModel.onAction(.fixtureListSelected(.upcoming))

        #expect(detail(viewModel).shownFixtureList == .upcoming)
        #expect(detail(viewModel).visibleFixtures.isEmpty)
    }

    @Test func aLeagueWithoutFixturesOpensOnUpcomingWithNothingToShow() async {
        let viewModel = await fixturesViewModel([])

        #expect(detail(viewModel).shownFixtureList == .upcoming)
        #expect(detail(viewModel).visibleFixtures.isEmpty)
    }

    @Test func theTeamFilterNarrowsBothLists() async {
        let viewModel = await fixturesViewModel([
            fixture("mine-played", home: "t1", away: "t2", startsAt: 100, finished: true),
            fixture("other-played", home: "t2", away: "t3", startsAt: 200, finished: true),
            fixture("mine-next", home: "t2", away: "t1", startsAt: 300, finished: false),
            fixture("other-next", home: "t2", away: "t3", startsAt: 400, finished: false),
        ], highlightTeamId: "t1")

        viewModel.onAction(.onlyTeamFixturesToggled(true))
        #expect(detail(viewModel).visibleFixtures.map(\.id) == ["mine-next"])

        viewModel.onAction(.fixtureListSelected(.played))
        #expect(detail(viewModel).visibleFixtures.map(\.id) == ["mine-played"])
    }

    @Test func theChosenListSurvivesARetry() async {
        let viewModel = await fixturesViewModel([
            fixture("p1", home: "t1", away: "t2", startsAt: 100, finished: true),
            fixture("u1", home: "t1", away: "t2", startsAt: 300, finished: false),
        ])
        viewModel.onAction(.fixtureListSelected(.played))

        viewModel.onAction(.retryClicked)
        await settle(viewModel)
        await settleFixtures(viewModel)

        #expect(detail(viewModel).shownFixtureList == .played)
    }

    private func detail(_ viewModel: LeagueDetailViewModel) -> LeagueDetailUi {
        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return LeagueDetailUi(leagueName: "", standings: [])
        }
        return detail
    }

    private func fixturesViewModel(_ fixtures: [Fixture], highlightTeamId: String? = nil) async -> LeagueDetailViewModel {
        let viewModel = makeViewModel(highlightTeamId: highlightTeamId, loadFixtures: { _ in
            DataResultSuccess(value: fixtures as NSArray)
        }) { _ in
            DataResultSuccess(value: LeagueDetail(league: League(id: "l1", name: "Liga"), standings: []))
        }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        viewModel.onAction(.tabSelected(.fixtures))
        await settleFixtures(viewModel)
        return viewModel
    }

    private func fixture(_ id: String, home: String, away: String, startsAt: Int64, finished: Bool) -> Fixture {
        Fixture(
            id: id,
            homeTeamId: home,
            homeTeamName: home,
            awayTeamId: away,
            awayTeamName: away,
            startsAt: KotlinInstant.companion.fromEpochMilliseconds(epochMilliseconds: startsAt * 1000),
            venue: nil,
            status: finished ? FixtureStatusFinished(score: FixtureScore(homeMatchesWon: 6, awayMatchesWon: 4)) : FixtureStatusScheduled.shared
        )
    }

    private func fixture(_ id: String, home: String, away: String) -> Fixture {
        Fixture(
            id: id,
            homeTeamId: home,
            homeTeamName: home,
            awayTeamId: away,
            awayTeamName: away,
            startsAt: KotlinInstant.companion.fromEpochMilliseconds(epochMilliseconds: 1_800_000_000_000),
            venue: nil,
            status: FixtureStatusScheduled.shared
        )
    }

    @Test func reportsTheScreenViewAndTheTeamOpened() {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics) { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

        viewModel.screenShown()
        viewModel.onAction(.teamClicked(teamId: "t1"))

        #expect(analytics.events == [
            LoggedEvent("screen_view", ["firebase_screen": "league_detail", "firebase_screen_class": "league_detail"]),
            LoggedEvent("detail_opened", ["kind": "team", "id": "t1", "from": "league_detail"]),
        ])
    }

    @Test func aTableCanBeSharedWhenSharingIsOnAndItHasATeam() async {
        let viewModel = makeViewModel(leagueTableShareEnabled: true) { _ in self.twoTeamLeague() }

        viewModel.loadIfNeeded()
        await settle(viewModel)

        guard case .content(let detail) = viewModel.uiState else {
            Issue.record("Expected content")
            return
        }
        #expect(detail.canShare)
    }

    @Test func aTableCannotBeSharedWhenSharingIsOffOrTheTableIsEmpty() async {
        let off = makeViewModel(leagueTableShareEnabled: false) { _ in self.twoTeamLeague() }
        let empty = makeViewModel(leagueTableShareEnabled: true) { _ in
            DataResultSuccess(value: LeagueDetail(league: League(id: "l1", name: "Liga"), standings: []))
        }

        off.loadIfNeeded()
        empty.loadIfNeeded()
        await settle(off)
        await settle(empty)

        for viewModel in [off, empty] {
            guard case .content(let detail) = viewModel.uiState else {
                Issue.record("Expected content")
                continue
            }
            #expect(!detail.canShare)
        }
    }

    @Test func tappingShareLogsItAndSendsTheTableWithTheMarkedTeam() async {
        let analytics = RecordingAnalyticsTracker()
        let drawnOn = Date(timeIntervalSince1970: 1_795_000_000)
        let viewModel = makeViewModel(highlightTeamId: "t2", analytics: analytics, leagueTableShareEnabled: true, now: { drawnOn }) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.shareClicked)

        let expected = LeagueTableShare(
            leagueName: "Liga",
            standings: [
                StandingRowUi(id: "t1", position: 1, teamName: "One", played: 2, points: 4, isThisTeam: false, opensTeam: true),
                StandingRowUi(id: "t2", position: 2, teamName: "Two", played: 2, points: 2, isThisTeam: true, opensTeam: true),
            ],
            highlightIsMyTeam: true,
            drawnOn: drawnOn
        )
        #expect(await events.next() == .shareLeagueTable(expected))
        #expect(analytics.events.contains(LoggedEvent("league_table_share_tapped", [:])))
    }

    @Test func theSharedTableCarriesItsLeagueLinkWhenThereIsOne() async {
        let viewModel = makeViewModel(leagueTableShareEnabled: true, linkTo: { "https://links.mobtt.example/l/\($0)" }) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.shareClicked)

        guard case .shareLeagueTable(let table) = await events.next() else {
            Issue.record("Expected a shareLeagueTable event")
            return
        }
        #expect(table.link == "https://links.mobtt.example/l/l1")
    }

    @Test func tappingShareWithSharingOffDoesNothing() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, leagueTableShareEnabled: false) { _ in self.twoTeamLeague() }
        viewModel.loadIfNeeded()
        await settle(viewModel)

        viewModel.onAction(.shareClicked)

        #expect(!analytics.events.contains(LoggedEvent("league_table_share_tapped", [:])))
    }

    private func twoTeamLeague() -> DataResult {
        DataResultSuccess(value: LeagueDetail(
            league: League(id: "l1", name: "Liga"),
            standings: [
                Standing(position: 1, teamId: "t1", teamName: "One", played: 2, points: 4),
                Standing(position: 2, teamId: "t2", teamName: "Two", played: 2, points: 2),
            ]
        ))
    }

    private func ranked(_ id: String, _ name: String, rank: Int?) -> RankedPlayer {
        RankedPlayer(
            player: Player(id: id, name: name, clubId: "c1"),
            rank: rank.map { KotlinInt(int: Int32($0)) },
            teamId: "t1",
            gamesPlayed: 4,
            matchesWon: 6,
            matchesLost: 2,
            ratingsCentralId: nil
        )
    }

    // MARK: Refresh

    private func standings(_ count: Int) -> DataResult {
        DataResultSuccess(value: LeagueDetail(
            league: League(id: "l1", name: "Liga"),
            standings: (1...count).map { Standing(position: Int32($0), teamId: "t\($0)", teamName: "Team \($0)", played: 2, points: 4) }
        ))
    }

    private func content(_ viewModel: LeagueDetailViewModel) -> LeagueDetailUi? {
        if case .content(let detail) = viewModel.uiState { detail } else { nil }
    }

    private func pulls(_ analytics: RecordingAnalyticsTracker) -> [LoggedEvent] {
        analytics.events.filter { $0.name == "pull_to_refresh" }
    }

    private func loaded(_ viewModel: LeagueDetailViewModel) async {
        viewModel.loadIfNeeded()
        await settle(viewModel)
    }

    @Test func aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() async {
        let analytics = RecordingAnalyticsTracker()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = makeViewModel(analytics: analytics, reportsScreenView: false, refreshDetail: { _ in
            for await _ in gate { break }
            return self.standings(3)
        }) { _ in self.standings(2) }
        await loaded(viewModel)

        let pull = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }

        #expect(content(viewModel)?.isRefreshing == true)
        #expect(content(viewModel)?.standings.count == 2)
        open.yield()
        await pull.value

        #expect(content(viewModel)?.isRefreshing == false)
        #expect(content(viewModel)?.standings.count == 3)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "league_detail", "result": "success"])])
    }

    @Test func aPullRefreshesOnlyThePagesAlreadyOpened() async {
        var fixtureRefreshes = 0
        var rankingRefreshes = 0
        let viewModel = makeViewModel(
            refreshRanking: { _ in
                rankingRefreshes += 1
                return DataResultSuccess(value: NSArray())
            },
            refreshFixtures: { _ in
                fixtureRefreshes += 1
                return DataResultSuccess(value: [self.fixture("fresh", home: "t1", away: "t2")] as NSArray)
            }
        ) { _ in self.twoTeamLeague() }
        await loaded(viewModel)
        viewModel.onAction(.tabSelected(.fixtures))
        await settleFixtures(viewModel)

        await viewModel.refresh()

        #expect(content(viewModel)?.visibleFixtures.map(\.id) == ["fresh"])
        #expect(fixtureRefreshes == 1)
        #expect(rankingRefreshes == 0)
    }

    @Test func aPullRefreshesTheRankingOnceItIsLoaded() async {
        var fixtureRefreshes = 0
        let viewModel = makeViewModel(
            refreshRanking: { _ in DataResultSuccess(value: [PlayerRankingRow(ranked: self.ranked("p1", "Anna", rank: 1), teamName: "One")] as NSArray) },
            refreshFixtures: { _ in
                fixtureRefreshes += 1
                return DataResultSuccess(value: NSArray())
            }
        ) { _ in self.twoTeamLeague() }
        await loaded(viewModel)
        viewModel.onAction(.tabSelected(.ranking))
        await settleRanking(viewModel)

        await viewModel.refresh()

        guard case .loaded(let rows) = content(viewModel)?.ranking else {
            Issue.record("Expected the ranking")
            return
        }
        #expect(rows.map(\.name) == ["Anna"])
        #expect(fixtureRefreshes == 1)
    }

    @Test func aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics, reportsScreenView: false, refreshDetail: { _ in self.offline }, snackbar: snackbar) { _ in self.standings(2) }
        await loaded(viewModel)
        await settleFixtures(viewModel)
        let before = content(viewModel)

        await viewModel.refresh()

        #expect(content(viewModel) == before)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "league_detail", "result": "failure"])])
    }

    @Test func aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(
            analytics: analytics,
            reportsScreenView: false,
            refreshDetail: { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) },
            snackbar: snackbar
        ) { _ in self.standings(2) }
        await loaded(viewModel)
        await settleFixtures(viewModel)
        let before = content(viewModel)

        await viewModel.refresh()

        #expect(content(viewModel) == before)
        #expect(snackbar.messages == [.refreshFailed()])
        #expect(!analytics.events.contains { $0.name == "no_connection_shown" })
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "league_detail", "result": "failure"])])
    }

    @Test func aFailedPageKeepsTheOldDataOfEveryPage() async {
        let viewModel = makeViewModel(
            refreshFixtures: { _ in self.offline },
            refreshDetail: { _ in self.standings(3) }
        ) { _ in self.standings(2) }
        await loaded(viewModel)
        viewModel.onAction(.tabSelected(.fixtures))
        await settleFixtures(viewModel)

        await viewModel.refresh()

        #expect(content(viewModel)?.standings.count == 2)
    }

    @Test func theOfflineSnackbarOfAPullPullsAgain() async {
        let snackbar = SnackbarController()
        var attempts = 0
        let viewModel = makeViewModel(refreshDetail: { _ in
            attempts += 1
            return attempts == 1 ? self.offline : self.standings(3)
        }, snackbar: snackbar) { _ in self.standings(2) }
        await loaded(viewModel)
        await viewModel.refresh()

        snackbar.messages.first?.onAction?()
        for _ in 0..<100 where content(viewModel)?.standings.count != 3 { await Task.yield() }

        #expect(content(viewModel)?.standings.count == 3)
    }

    @Test func aPullWhileLoadingDoesNothing() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let (gate, _) = AsyncStream<Void>.makeStream()
        let viewModel = makeViewModel(analytics: analytics, reportsScreenView: false, refreshDetail: { _ in
            refreshes += 1
            return self.standings(3)
        }) { _ in
            for await _ in gate { break }
            return self.standings(2)
        }
        viewModel.loadIfNeeded()
        for _ in 0..<20 { await Task.yield() }
        #expect(viewModel.uiState == .loading)

        await viewModel.refresh()

        #expect(refreshes == 0)
        #expect(pulls(analytics).isEmpty)
    }

    @Test func aPullOnTheErrorScreenDoesNothing() async {
        var refreshes = 0
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(refreshDetail: { _ in
            refreshes += 1
            return self.standings(3)
        }, snackbar: snackbar) { _ in DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }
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
        let viewModel = makeViewModel(analytics: analytics, reportsScreenView: false, refreshDetail: { _ in
            refreshes += 1
            for await _ in gate { break }
            return self.standings(3)
        }) { _ in self.standings(2) }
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
            return attempts == 1 ? self.offline : self.standings(3)
        }) { _ in self.standings(2) }
        await loaded(viewModel)
        await viewModel.refresh()

        await viewModel.refresh()

        #expect(content(viewModel)?.standings.count == 3)
    }

    private func makeViewModel(
        highlightTeamId: String? = nil,
        openedFromTeamId: String? = nil,
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker(),
        reportsScreenView: Bool = true,
        leagueTableShareEnabled: Bool = false,
        linkTo: @escaping (String) -> String? = { _ in nil },
        now: @escaping () -> Date = Date.init,
        observeUserContext: AsyncStream<DataResult> = AsyncStream { $0.finish() },
        rememberPlayer: @escaping (Player) async throws -> Void = { _ in },
        loadRanking: @escaping (String) async throws -> DataResult = { _ in DataResultSuccess(value: NSArray()) },
        loadFixtures: @escaping (String) async throws -> DataResult = { _ in DataResultSuccess(value: NSArray()) },
        refreshRanking: @escaping (String) async throws -> DataResult = { _ in DataResultSuccess(value: NSArray()) },
        refreshFixtures: @escaping (String) async throws -> DataResult = { _ in DataResultSuccess(value: NSArray()) },
        refreshDetail: @escaping (String) async throws -> DataResult = { _ in DataResultSuccess(value: LeagueDetail(league: League(id: "l1", name: "Liga"), standings: [])) },
        snackbar: SnackbarController? = nil,
        loadDetail: @escaping (String) async throws -> DataResult
    ) -> LeagueDetailViewModel {
        LeagueDetailViewModel(
            leagueId: "l1",
            highlightTeamId: highlightTeamId,
            openedFromTeamId: openedFromTeamId,
            loadDetail: loadDetail,
            loadFixtures: loadFixtures,
            loadRanking: loadRanking,
            refreshDetail: refreshDetail,
            refreshFixtures: refreshFixtures,
            refreshRanking: refreshRanking,
            observeUserContext: observeUserContext,
            rememberPlayer: rememberPlayer,
            snackbar: snackbar ?? SnackbarController(),
            leagueTableShareEnabled: leagueTableShareEnabled,
            linkTo: linkTo,
            now: now,
            analytics: analytics,
            reportsScreenView: reportsScreenView
        )
    }

    private var offline: DataResult { DataResultNoConnection(error: NoConnection(message: "offline", cause: nil)) }

    private func settleFixtures(_ viewModel: LeagueDetailViewModel) async {
        for _ in 0..<200 {
            if case .content(let detail) = viewModel.uiState, detail.fixtures != .loading { return }
            await Task.yield()
        }
    }

    private func settleRanking(_ viewModel: LeagueDetailViewModel) async {
        for _ in 0..<200 {
            if case .content(let detail) = viewModel.uiState, detail.ranking != .loading { return }
            await Task.yield()
        }
    }

    private func settle(_ viewModel: LeagueDetailViewModel) async {
        for _ in 0..<100 where viewModel.uiState == .loading {
            await Task.yield()
        }
    }
}
