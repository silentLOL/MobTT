package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail

import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.ui.section.SectionUi
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.domain.club.FixtureScore
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.domain.club.GetLeagueDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.GetLeagueFixturesUseCase
import at.stefanirndorfer.mobtt.domain.club.LeagueTableSharing
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.player.RankedPlayer
import at.stefanirndorfer.mobtt.domain.user.GetPlayerRankingUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.PlayerRankingRow
import at.stefanirndorfer.mobtt.domain.user.RememberPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.UserSelection
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.FakeClubData
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailTab
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailUiState
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueFixtureList
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueTableShare
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class LeagueDetailViewModelTest {
    private val data = FakeClubData()
    private val analytics = RecordingAnalyticsTracker()
    private val snackbar = SnackbarController()
    private var leagueTableShareEnabled = true
    private var linksHost: String? = null

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(
        highlightTeamId: String? = "t1",
        openedFromTeamId: String? = highlightTeamId,
        reportsScreenView: Boolean = true,
    ): LeagueDetailViewModel {
        val viewModel = LeagueDetailViewModel(
            "l1",
            highlightTeamId,
            openedFromTeamId,
            GetLeagueDetailUseCase(data),
            GetLeagueFixturesUseCase(data),
            GetPlayerRankingUseCase(data, data),
            ObserveUserContextUseCase(data, data, data, data),
            RememberPlayerUseCase(data),
            snackbar,
            leagueTableSharing = LeagueTableSharing(leagueTableShareEnabled),
            analytics = analytics,
            links = FixtureLinks(linksHost, sharingEnabled = true),
            reportsScreenView = reportsScreenView,
            clock = object : Clock {
                override fun now() = Instant.parse("2026-11-29T10:00:00Z")
            },
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun unavailableDataShowsErrorAndRetryRecovers() = runTest {
        data.unavailable = true
        val viewModel = viewModel()
        assertEquals(LeagueDetailUiState.Error, viewModel.uiState.value)

        data.unavailable = false
        viewModel.onAction(LeagueDetailAction.RetryClicked)

        assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value)
    }

    private fun LeagueDetailViewModel.content() = assertIs<LeagueDetailUiState.Content>(uiState.value)

    @Test
    fun anEmptyTableIsContentNotAnError() = runTest {
        assertTrue(viewModel().content().detail.standings.isEmpty())
    }

    @Test
    fun noConnectionShowsTheErrorAndOneSnackbarAndEvent() = runTest {
        data.unavailable = true
        data.offline = true

        val viewModel = viewModel()

        assertEquals(LeagueDetailUiState.Error, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "league_detail"))), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun aFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        data.unavailable = true

        viewModel()

        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun noConnectionOnTheFixturesAndRankingPagesShowsOneSnackbar() = runTest {
        data.fixturesUnavailable = true
        data.rankingUnavailable = true
        data.offline = true
        val viewModel = viewModel()

        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Ranking))

        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
    }

    @Test
    fun theSnackbarRetryReloadsTheOpenedPages() = runTest {
        data.fixturesUnavailable = true
        data.offline = true
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        data.fixturesUnavailable = false
        snackbar.messages.single().onAction?.invoke()

        assertIs<SectionUi.Loaded<*>>(viewModel.content().fixtures)
    }

    @Test
    fun theScreenOpensOnTheFixturesAndTheRankingIsNotLoaded() = runTest {
        val state = viewModel().content()

        assertEquals(LeagueDetailTab.Fixtures, state.selectedTab)
        assertEquals(1, data.leagueFixtureReads)
        assertEquals(0, data.rankingReads)
    }

    @Test
    fun selectingTheFixturesTabLoadsThemOnceAndKeepsThemWhenLeaving() = runTest {
        data.leagueFixtures = listOf(fixture("mine", "t1", "t2"))
        val viewModel = viewModel()

        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Standings))
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))
        assertEquals(LeagueDetailTab.Fixtures, viewModel.content().selectedTab)
        assertEquals(listOf("mine"), viewModel.content().visibleFixtures.map { it.id })

        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Standings))
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        assertEquals(1, data.leagueFixtureReads)
        assertEquals(listOf("mine"), viewModel.content().visibleFixtures.map { it.id })
    }

    @Test
    fun fixturesXttvCannotAnswerForLeaveTheRestOfTheLeague() = runTest {
        data.fixturesUnavailable = true
        val viewModel = viewModel()

        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        assertEquals(SectionUi.Unavailable, viewModel.content().fixtures)
    }

    @Test
    fun selectingTheRankingTabLoadsItWithoutTheFixtures() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Ranking))

        assertIs<SectionUi.Loaded<*>>(viewModel.content().ranking)
        assertEquals(1, data.rankingReads)
    }

    @Test
    fun theTeamFilterNarrowsTheFixturesToTheHighlightedTeam() = runTest {
        data.leagueFixtures = listOf(fixture("mine", "t1", "t2"), fixture("other", "t2", "t3"))
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))
        assertEquals(listOf("mine"), assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value).visibleFixtures.map { it.id })

        viewModel.onAction(LeagueDetailAction.OnlyTeamFixturesToggled(false))
        assertEquals(listOf("mine", "other"), assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value).visibleFixtures.map { it.id })

        viewModel.onAction(LeagueDetailAction.OnlyTeamFixturesToggled(true))
        assertEquals(1, assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value).visibleFixtures.size)
    }

    @Test
    fun selectingATabReportsItButTheOpeningTabIsNot() = runTest {
        val viewModel = viewModel()
        assertTrue(analytics.events.none { it.name == "league_detail_tab_selected" })

        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Ranking))

        assertEquals(LoggedEvent("league_detail_tab_selected", mapOf("tab" to "ranking")), analytics.events.last())
    }

    @Test
    fun selectingTheTabAlreadyShownReportsNothing() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        assertTrue(analytics.events.none { it.name == "league_detail_tab_selected" })
    }

    @Test
    fun retryReloadsOnlyTheTabsAlreadyOpened() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        viewModel.onAction(LeagueDetailAction.RetryClicked)

        assertEquals(2, data.leagueFixtureReads)
        assertEquals(0, data.rankingReads)
    }

    private fun fixture(
        id: String,
        home: String,
        away: String,
        startsAtSeconds: Long = 1_800_000_000,
        finished: Boolean = false,
    ) = Fixture(
        id = id,
        homeTeamId = home,
        homeTeamName = home,
        awayTeamId = away,
        awayTeamName = away,
        startsAt = Instant.fromEpochSeconds(startsAtSeconds),
        venue = null,
        status = if (finished) FixtureStatus.Finished(FixtureScore(6, 4)) else FixtureStatus.Scheduled,
    )

    @Test
    fun theFixturesTabOpensOnUpcomingWithTheSoonestFixtureFirst() = runTest {
        data.leagueFixtures = listOf(
            fixture("later", "t1", "t2", startsAtSeconds = 300),
            fixture("played", "t1", "t3", startsAtSeconds = 100, finished = true),
            fixture("soon", "t2", "t3", startsAtSeconds = 200),
        )
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))
        viewModel.onAction(LeagueDetailAction.OnlyTeamFixturesToggled(false))

        val state = viewModel.content()
        assertEquals(LeagueFixtureList.Upcoming, state.shownFixtureList)
        assertEquals(listOf("soon", "later"), state.visibleFixtures.map { it.id })
    }

    @Test
    fun choosingPlayedShowsTheFinishedFixturesLatestFirst() = runTest {
        data.leagueFixtures = listOf(
            fixture("old", "t1", "t2", startsAtSeconds = 100, finished = true),
            fixture("open", "t2", "t3", startsAtSeconds = 400),
            fixture("recent", "t1", "t3", startsAtSeconds = 300, finished = true),
        )
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        viewModel.onAction(LeagueDetailAction.FixtureListSelected(LeagueFixtureList.Played))

        assertEquals(LeagueFixtureList.Played, viewModel.content().shownFixtureList)
        assertEquals(listOf("recent", "old"), viewModel.content().visibleFixtures.map { it.id })
    }

    @Test
    fun aScheduledFixtureWhoseStartHasPassedStaysUpcoming() = runTest {
        data.leagueFixtures = listOf(fixture("late-result", "t1", "t2", startsAtSeconds = 1))
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        assertEquals(listOf("late-result"), viewModel.content().visibleFixtures.map { it.id })
    }

    @Test
    fun withNoUpcomingFixtureTheFixturesTabOpensOnPlayed() = runTest {
        data.leagueFixtures = listOf(fixture("done", "t1", "t2", finished = true))
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        assertEquals(LeagueFixtureList.Played, viewModel.content().shownFixtureList)
        assertEquals(listOf("done"), viewModel.content().visibleFixtures.map { it.id })
    }

    @Test
    fun theUsersChoiceOfListIsNotOverriddenByTheFallback() = runTest {
        data.leagueFixtures = listOf(fixture("done", "t1", "t2", finished = true))
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        viewModel.onAction(LeagueDetailAction.FixtureListSelected(LeagueFixtureList.Upcoming))

        assertEquals(LeagueFixtureList.Upcoming, viewModel.content().shownFixtureList)
        assertTrue(viewModel.content().visibleFixtures.isEmpty())
    }

    @Test
    fun aTeamFilterThatEmptiesUpcomingDoesNotSwitchTheListToPlayed() = runTest {
        data.leagueFixtures = listOf(
            fixture("other-next", "t2", "t3", startsAtSeconds = 200),
            fixture("mine-done", "t1", "t2", startsAtSeconds = 100, finished = true),
        )
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        viewModel.onAction(LeagueDetailAction.OnlyTeamFixturesToggled(true))

        assertEquals(LeagueFixtureList.Upcoming, viewModel.content().shownFixtureList)
        assertTrue(viewModel.content().visibleFixtures.isEmpty())
    }

    @Test
    fun theTeamFilterNarrowsBothLists() = runTest {
        data.leagueFixtures = listOf(
            fixture("mine-next", "t1", "t2", startsAtSeconds = 300),
            fixture("other-next", "t2", "t3", startsAtSeconds = 200),
            fixture("mine-done", "t3", "t1", startsAtSeconds = 100, finished = true),
            fixture("other-done", "t2", "t3", startsAtSeconds = 50, finished = true),
        )
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))
        viewModel.onAction(LeagueDetailAction.OnlyTeamFixturesToggled(true))
        assertEquals(listOf("mine-next"), viewModel.content().visibleFixtures.map { it.id })

        viewModel.onAction(LeagueDetailAction.FixtureListSelected(LeagueFixtureList.Played))

        assertEquals(listOf("mine-done"), viewModel.content().visibleFixtures.map { it.id })
    }

    @Test
    fun everyStandingsRowOpensItsTeamExceptTheTeamTheUserCameFrom() = runTest {
        val viewModel = viewModel(highlightTeamId = "t1", openedFromTeamId = "t1")

        val state = assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value)
        assertFalse(state.opensTeam("t1"))
        assertTrue(state.opensTeam("t2"))
    }

    @Test
    fun aHighlightedTeamTheUserDidNotComeFromStillOpens() = runTest {
        val viewModel = viewModel(highlightTeamId = "t1", openedFromTeamId = null)

        val state = assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value)
        assertTrue(state.isThisTeam("t1"))
        assertTrue(state.opensTeam("t1"))
    }

    @Test
    fun aTeamHighlightedFromTheLeagueTabIsMyTeam() = runTest {
        assertTrue(assertIs<LeagueDetailUiState.Content>(viewModel(highlightTeamId = "t1", openedFromTeamId = null).uiState.value).highlightIsMyTeam)
    }

    @Test
    fun aTeamTheUserCameFromIsNotCalledMyTeam() = runTest {
        assertFalse(assertIs<LeagueDetailUiState.Content>(viewModel(highlightTeamId = "t1", openedFromTeamId = "t1").uiState.value).highlightIsMyTeam)
    }

    @Test
    fun insideTheLeagueTabTheScreenViewIsLeftToTheTab() = runTest {
        viewModel(reportsScreenView = false)

        assertTrue(analytics.events.none { it.name == "screen_view" })
    }

    @Test
    fun tappingATeamSendsAnOpenTeamEvent() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<LeagueDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(LeagueDetailAction.TeamClicked("t2"))

        assertEquals(listOf<LeagueDetailEvent>(LeagueDetailEvent.OpenTeam("t2")), events)
    }

    @Test
    fun tappingTheInfoButtonSendsAnOpenFixtureEventAndReportsIt() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<LeagueDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(LeagueDetailAction.FixtureInfoClicked("f1"))

        assertEquals(listOf<LeagueDetailEvent>(LeagueDetailEvent.OpenFixture("f1")), events)
        assertEquals(
            LoggedEvent("detail_opened", mapOf("kind" to "fixture", "from" to "league_detail")),
            analytics.events.last(),
        )
    }

    @Test
    fun reportsTheScreenViewAndTheTeamOpened() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(LeagueDetailAction.TeamClicked("t1"))

        assertEquals(
            listOf(
                LoggedEvent("screen_view", mapOf("firebase_screen" to "league_detail", "firebase_screen_class" to "league_detail")),
                LoggedEvent("detail_opened", mapOf("kind" to "team", "from" to "league_detail")),
            ),
            analytics.events,
        )
    }

    private val table = listOf(
        Standing(position = 1, teamId = "t1", teamName = "Olympic 1", played = 6, points = 10),
        Standing(position = 2, teamId = "t2", teamName = "Hagenberg 3", played = 6, points = 8),
    )

    @Test
    fun aLoadedTableCanBeShared() = runTest {
        data.standings = table

        assertTrue(viewModel().content().canShare)
    }

    @Test
    fun withSharingSwitchedOffTheTableCannotBeShared() = runTest {
        data.standings = table
        leagueTableShareEnabled = false

        assertFalse(viewModel().content().canShare)
    }

    @Test
    fun anEmptyTableCannotBeShared() = runTest {
        assertFalse(viewModel().content().canShare)
    }

    @Test
    fun sharingTheTableReportsItAndSendsTheTableWithTheMarkedTeam() = runTest {
        data.standings = table
        val viewModel = viewModel(highlightTeamId = "t1", openedFromTeamId = null)

        viewModel.onAction(LeagueDetailAction.ShareClicked)

        assertEquals(
            LeagueDetailEvent.ShareLeagueTable(
                LeagueTableShare(leagueName = "Liga", standings = table, highlightTeamId = "t1", highlightIsMyTeam = true, drawnOn = LocalDate(2026, 11, 29)),
                link = null,
            ),
            viewModel.events.first(),
        )
        assertEquals(listOf(LoggedEvent("league_table_share_tapped", emptyMap())), analytics.events.filter { it.name == "league_table_share_tapped" })
    }

    @Test
    fun theSharedTableCarriesTheLeagueLinkWhenThereIsALinksDomain() = runTest {
        linksHost = "links.mobtt.example"
        data.standings = table
        val viewModel = viewModel()

        viewModel.onAction(LeagueDetailAction.ShareClicked)

        assertEquals("https://links.mobtt.example/l/l1", assertIs<LeagueDetailEvent.ShareLeagueTable>(viewModel.events.first()).link)
    }

    @Test
    fun aTableThatCannotBeSharedSendsNothingAndReportsNothing() = runTest {
        leagueTableShareEnabled = false
        data.standings = table
        val viewModel = viewModel()

        viewModel.onAction(LeagueDetailAction.ShareClicked)

        assertTrue(analytics.events.none { it.name == "league_table_share_tapped" })
    }

    private fun ranked(id: String, name: String, rank: Int?) = RankedPlayer(Player(id, name, clubId = "c1"), rank = rank, teamId = "t1", gamesPlayed = 4, matchesWon = 6, matchesLost = 2)

    @Test
    fun theRankingFollowsTheLeagueWithTeamNames() = runTest {
        data.standings = listOf(Standing(position = 1, teamId = "t1", teamName = "Olympic 1", played = 6, points = 10))
        data.ranking = listOf(ranked("p2", "Bea", null), ranked("p1", "Anna", 1))
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Ranking))

        val ranking = assertIs<SectionUi.Loaded<List<PlayerRankingRow>>>(assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value).ranking)
        assertEquals(listOf("Anna", "Bea"), ranking.value.map { it.ranked.player.name })
        assertEquals(listOf("Olympic 1", "Olympic 1"), ranking.value.map { it.teamName })
    }

    @Test
    fun theLeagueShowsBeforeTheRankingArrives() = runTest {
        val gate = CompletableDeferred<Unit>()
        data.rankingGate = gate
        data.ranking = listOf(ranked("p1", "Anna", 1))
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Ranking))

        assertEquals(SectionUi.Loading, assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value).ranking)

        gate.complete(Unit)
        assertIs<SectionUi.Loaded<List<PlayerRankingRow>>>(assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value).ranking)
    }

    @Test
    fun aRankingXttvCannotAnswerForLeavesTheRestOfTheLeague() = runTest {
        data.rankingUnavailable = true
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Ranking))

        assertEquals(SectionUi.Unavailable, assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value).ranking)
    }

    @Test
    fun myPlayerIsMarkedInTheRanking() = runTest {
        data.players = listOf(Player("p1", "Anna", clubId = "c1"))
        data.selection.value = UserSelection.MyPlayer("p1")
        data.ranking = listOf(ranked("p1", "Anna", 1), ranked("p2", "Bea", 2))
        val viewModel = viewModel()

        val state = assertIs<LeagueDetailUiState.Content>(viewModel.uiState.value)
        assertTrue(state.isMyPlayer("p1"))
        assertFalse(state.isMyPlayer("p2"))
    }

    @Test
    fun tappingAPlayerOpensThemAndReportsIt() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<LeagueDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(LeagueDetailAction.PlayerClicked("p1"))

        assertEquals(listOf<LeagueDetailEvent>(LeagueDetailEvent.OpenPlayer("p1")), events)
        assertEquals(
            LoggedEvent("detail_opened", mapOf("kind" to "player", "from" to "league_detail")),
            analytics.events.last(),
        )
    }

    @Test
    fun aPlayerTappedInTheRankingIsSavedBeforeTheirScreenOpens() = runTest {
        data.ranking = listOf(ranked("p1", "Anna", 1), ranked("p2", "Bea", 2))
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Ranking))
        val events = mutableListOf<LeagueDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) {
            viewModel.events.collect {
                // The Player screen resolves the Player as soon as it opens, so they must be saved by then.
                assertEquals(listOf(Player("p2", "Bea", clubId = "c1")), data.remembered)
                events += it
            }
        }

        viewModel.onAction(LeagueDetailAction.PlayerClicked("p2"))

        assertEquals(listOf<LeagueDetailEvent>(LeagueDetailEvent.OpenPlayer("p2")), events)
    }

    private fun LeagueDetailViewModel.pull() = onAction(LeagueDetailAction.RefreshRequested)

    private fun pulls() = analytics.events.filter { it.name == "pull_to_refresh" }

    @Test
    fun aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() = runTest {
        data.standings = table
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel()
        data.forcedStandingsGate = gate

        viewModel.pull()

        assertTrue(viewModel.content().isRefreshing)
        assertEquals(table, viewModel.content().detail.standings)
        gate.complete(Unit)
        assertFalse(viewModel.content().isRefreshing)
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "league_detail", "result" to "success"))), pulls())
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPullReplacesTheOldDataWithTheFreshData() = runTest {
        data.standings = table.take(1)
        val viewModel = viewModel()

        data.standings = table
        viewModel.pull()

        assertEquals(table, viewModel.content().detail.standings)
        assertEquals(2, data.forcedReads)
    }

    @Test
    fun aPullRefreshesOnlyThePagesAlreadyOpened() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Fixtures))

        data.leagueFixtures = listOf(fixture("fresh", "t1", "t2"))
        viewModel.pull()

        assertEquals(listOf("fresh"), viewModel.content().visibleFixtures.map { it.id })
        assertEquals(2, data.forcedReads)
        assertEquals(0, data.rankingReads)
    }

    @Test
    fun aPullRefreshesTheRankingOnceItIsLoaded() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(LeagueDetailAction.TabSelected(LeagueDetailTab.Ranking))

        data.ranking = listOf(ranked("p1", "Anna", 1))
        viewModel.pull()

        val ranking = assertIs<SectionUi.Loaded<List<PlayerRankingRow>>>(viewModel.content().ranking)
        assertEquals(listOf("Anna"), ranking.value.map { it.ranked.player.name })
        assertEquals(2, data.leagueFixtureReads)
    }

    @Test
    fun aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() = runTest {
        data.standings = table
        val viewModel = viewModel()
        val before = viewModel.content()
        data.unavailable = true
        data.offline = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "league_detail", "result" to "failure"))), pulls())
    }

    @Test
    fun aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() = runTest {
        data.standings = table
        val viewModel = viewModel()
        val before = viewModel.content()
        data.unavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertTrue(analytics.events.none { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "league_detail", "result" to "failure"))), pulls())
    }

    @Test
    fun aFailedPullCanBePulledAgainAtOnce() = runTest {
        data.standings = table.take(1)
        val viewModel = viewModel()
        data.unavailable = true
        viewModel.pull()
        assertFalse(viewModel.content().isRefreshing)

        data.unavailable = false
        data.standings = table
        viewModel.pull()

        assertEquals(table, viewModel.content().detail.standings)
    }

    @Test
    fun theOfflineSnackbarOfAPullRetriesThePull() = runTest {
        data.standings = table.take(1)
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true
        viewModel.pull()

        data.unavailable = false
        data.standings = table
        snackbar.messages.single().onAction?.invoke()

        assertEquals(table, viewModel.content().detail.standings)
    }

    @Test
    fun aPullWhileLoadingDoesNothing() = runTest {
        data.standingsGate = CompletableDeferred()
        val viewModel = viewModel()
        assertEquals(LeagueDetailUiState.Loading, viewModel.uiState.value)

        viewModel.pull()

        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnTheErrorScreenDoesNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.pull()

        assertEquals(LeagueDetailUiState.Error, viewModel.uiState.value)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aSecondPullWhileOneRunsIsIgnored() = runTest {
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel()
        data.forcedStandingsGate = gate

        viewModel.pull()
        viewModel.pull()
        gate.complete(Unit)

        assertEquals(2, data.forcedReads)
        assertEquals(1, pulls().size)
    }

    @Test
    fun retryAfterAPullReloadsFromTheCache() = runTest {
        data.standings = table.take(1)
        val viewModel = viewModel()
        data.standings = table
        viewModel.pull()

        data.standings = table.take(1)
        viewModel.onAction(LeagueDetailAction.RetryClicked)

        assertEquals(table.take(1), viewModel.content().detail.standings)
    }
}
