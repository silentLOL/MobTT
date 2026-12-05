package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab

import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.GetTeamDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.Team
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.user.ObserveMyTeamsUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.UserSelection
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.FakeClubData
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab.models.LeagueTabAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab.models.LeagueTabEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab.models.LeagueTabUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class LeagueTabViewModelTest {
    private val data = FakeClubData()
    private val analytics = RecordingAnalyticsTracker()
    private val snackbar = SnackbarController()
    private val anna = Player("p1", "Anna", clubId = "c1")
    private val bea = Player("p2", "Bea", clubId = "c1")

    @Before
    fun setUp() {
        Dispatchers.setMain(UnconfinedTestDispatcher())
        data.players = listOf(anna, bea)
        data.teams = listOf(Team("t1", "Olympic 1", "c1", "l1"), Team("t2", "Olympic 2", "c1", "l2"))
    }

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): LeagueTabViewModel {
        val viewModel = LeagueTabViewModel(
            ObserveMyTeamsUseCase(ObserveUserContextUseCase(data, data, data, data), data, GetTeamDetailUseCase(data, data, data, data)),
            snackbar,
            analytics,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    private fun TestScope.events(viewModel: LeagueTabViewModel) = mutableListOf<LeagueTabEvent>().also { events ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }
    }

    private fun lineup(vararg players: Player) = players.map { LineupPlayer(it.id, it.name) }

    @Test
    fun withoutMyPlayerTheTabAsksToChooseOne() = runTest {
        assertEquals(LeagueTabUiState.NoMyPlayer, viewModel().uiState.value)
    }

    @Test
    fun myClubAloneStillAsksToChooseMyPlayer() = runTest {
        data.selection.value = UserSelection.MyClub("c1")

        assertEquals(LeagueTabUiState.NoMyPlayer, viewModel().uiState.value)
    }

    @Test
    fun oneTeamOpensItsLeagueWithTheTeamHighlighted() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna))

        assertEquals(LeagueTabUiState.League(leagueId = "l1", teamId = "t1"), viewModel().uiState.value)
    }

    @Test
    fun noLineupNamingMyPlayerSaysNoTeamWasFound() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")

        assertEquals(LeagueTabUiState.NoTeam(playerId = "p1", playerName = "Anna"), viewModel().uiState.value)
    }

    @Test
    fun theTabFollowsAChangeOfMyPlayer() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna), "t2" to lineup(bea))
        val viewModel = viewModel()

        data.selection.value = UserSelection.MyPlayer("p2")

        assertEquals(LeagueTabUiState.League(leagueId = "l2", teamId = "t2"), viewModel.uiState.value)
    }

    @Test
    fun unavailableDataShowsAnErrorAndRetryRecovers() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna))
        data.unavailable = true
        val viewModel = viewModel()
        assertEquals(LeagueTabUiState.Unavailable, viewModel.uiState.value)

        data.unavailable = false
        viewModel.onAction(LeagueTabAction.RetryClicked)

        assertEquals(LeagueTabUiState.League(leagueId = "l1", teamId = "t1"), viewModel.uiState.value)
    }

    @Test
    fun noConnectionShowsUnavailableAndOneSnackbarAndEvent() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna))
        data.teamsUnavailable = true
        data.offline = true

        val viewModel = viewModel()

        assertEquals(LeagueTabUiState.Unavailable, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "league"))), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun aFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna))
        data.teamsUnavailable = true

        viewModel()

        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun theSnackbarRetryReloadsTheTab() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna))
        data.teamsUnavailable = true
        data.offline = true
        val viewModel = viewModel()

        data.teamsUnavailable = false
        snackbar.messages.single().onAction?.invoke()

        assertEquals(LeagueTabUiState.League(leagueId = "l1", teamId = "t1"), viewModel.uiState.value)
    }

    @Test
    fun theTabKeepsFollowingMyPlayerAfterXttvCouldNotAnswer() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t2" to lineup(bea))
        data.teamsUnavailable = true
        val viewModel = viewModel()
        assertEquals(LeagueTabUiState.Unavailable, viewModel.uiState.value)

        data.teamsUnavailable = false
        data.selection.value = UserSelection.MyPlayer("p2")

        assertEquals(LeagueTabUiState.League(leagueId = "l2", teamId = "t2"), viewModel.uiState.value)
    }

    @Test
    fun theEmptyStateButtonOpensThePlayerPicker() = runTest {
        val viewModel = viewModel()
        val events = events(viewModel)

        viewModel.onAction(LeagueTabAction.ChoosePlayerClicked)

        assertEquals(listOf<LeagueTabEvent>(LeagueTabEvent.OpenChoosePlayer), events)
    }

    @Test
    fun theNoTeamLinkOpensMyPlayer() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        val viewModel = viewModel()
        val events = events(viewModel)

        viewModel.onAction(LeagueTabAction.MyPlayerClicked("p1"))

        assertEquals(listOf<LeagueTabEvent>(LeagueTabEvent.OpenPlayer("p1")), events)
    }

    @Test
    fun reportsTheScreenView() = runTest {
        viewModel()

        assertEquals(listOf(LoggedEvent("screen_view", mapOf("firebase_screen" to "league", "firebase_screen_class" to "league"))), analytics.events)
    }

    @Test
    fun severalTeamsListOneCardPerTeam() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna), "t2" to lineup(anna))

        val state = assertIs<LeagueTabUiState.Teams>(viewModel().uiState.value)

        assertEquals(listOf("t1", "t2"), state.teams.map { it.team.id })
    }

    @Test
    fun twoTeamsInTheSameLeagueGiveTwoCards() = runTest {
        data.teams = listOf(Team("t1", "Olympic 1", "c1", "l1"), Team("t2", "Olympic 2", "c1", "l1"))
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna), "t2" to lineup(anna))

        val state = assertIs<LeagueTabUiState.Teams>(viewModel().uiState.value)

        assertEquals(listOf("l1", "l1"), state.teams.map { it.league?.id })
    }

    @Test
    fun tappingACardOpensItsLeagueWithTheTeamAndReportsIt() = runTest {
        val viewModel = viewModel()
        val events = events(viewModel)

        viewModel.onAction(LeagueTabAction.TeamCardClicked(leagueId = "l2", teamId = "t2"))

        assertEquals(listOf<LeagueTabEvent>(LeagueTabEvent.OpenLeague(leagueId = "l2", teamId = "t2")), events)
        assertEquals(
            LoggedEvent("detail_opened", mapOf("kind" to "league", "from" to "league")),
            analytics.events.last(),
        )
    }

    private fun LeagueTabViewModel.pull() = onAction(LeagueTabAction.RefreshRequested)

    private fun LeagueTabViewModel.teams() = assertIs<LeagueTabUiState.Teams>(uiState.value)

    private fun pulls() = analytics.events.filter { it.name == "pull_to_refresh" }

    private fun givenTwoTeams() {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna), "t2" to lineup(anna))
    }

    @Test
    fun aPullKeepsTheCardsRaisesThenClearsTheRefreshingFlagAndReportsSuccess() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()
        val before = viewModel.teams()
        val gate = CompletableDeferred<Unit>()
        data.forcedStandingsGate = gate

        viewModel.pull()

        assertTrue(viewModel.teams().isRefreshing)
        assertEquals(before.teams, viewModel.teams().teams)
        gate.complete(Unit)
        assertFalse(viewModel.teams().isRefreshing)
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "league", "result" to "success"))), pulls())
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPullReplacesTheOldCardsWithTheFreshOnes() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()

        data.teams = data.teams + Team("t3", "Olympic 3", "c1", "l1")
        data.lineups = data.lineups + ("t3" to lineup(anna))
        viewModel.pull()

        assertEquals(listOf("t1", "t2", "t3"), viewModel.teams().teams.map { it.team.id })
    }

    @Test
    fun aPullThatLeavesOneTeamShowsItsLeague() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()

        data.lineups = mapOf("t1" to lineup(anna))
        viewModel.pull()

        assertEquals(LeagueTabUiState.League(leagueId = "l1", teamId = "t1"), viewModel.uiState.value)
    }

    @Test
    fun aPullReadsTheTeamsLineupsStandingsAndFixturesFromXttvAgain() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()

        viewModel.pull()

        // The Club's Teams and both lineups, then each of My Teams' lineup, standings and Fixtures.
        assertEquals(1 + 2 + 2 * 3, data.forcedReads)
    }

    @Test
    fun aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheCards() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()
        val before = viewModel.teams()
        data.unavailable = true
        data.offline = true

        viewModel.pull()

        assertEquals(before, viewModel.teams())
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "league", "result" to "failure"))), pulls())
    }

    @Test
    fun aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheCards() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()
        val before = viewModel.teams()
        data.unavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.teams())
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertTrue(analytics.events.none { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "league", "result" to "failure"))), pulls())
    }

    @Test
    fun aFailedPullCanBePulledAgainAtOnce() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()
        data.unavailable = true
        viewModel.pull()
        assertFalse(viewModel.teams().isRefreshing)

        data.unavailable = false
        data.teams = data.teams + Team("t3", "Olympic 3", "c1", "l1")
        data.lineups = data.lineups + ("t3" to lineup(anna))
        viewModel.pull()

        assertEquals(3, viewModel.teams().teams.size)
    }

    @Test
    fun theOfflineSnackbarOfAPullRetriesThePull() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true
        viewModel.pull()

        data.unavailable = false
        data.teams = data.teams + Team("t3", "Olympic 3", "c1", "l1")
        data.lineups = data.lineups + ("t3" to lineup(anna))
        snackbar.messages.single().onAction?.invoke()

        assertEquals(3, viewModel.teams().teams.size)
    }

    @Test
    fun aPullWhileLoadingDoesNothing() = runTest {
        givenTwoTeams()
        data.standingsGate = CompletableDeferred()
        val viewModel = viewModel()
        assertEquals(LeagueTabUiState.Loading, viewModel.uiState.value)

        viewModel.pull()

        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnTheErrorStateDoesNothing() = runTest {
        givenTwoTeams()
        data.teamsUnavailable = true
        val viewModel = viewModel()
        assertEquals(LeagueTabUiState.Unavailable, viewModel.uiState.value)

        viewModel.pull()

        assertEquals(LeagueTabUiState.Unavailable, viewModel.uiState.value)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnTheEmptyStatesDoesNothing() = runTest {
        val viewModel = viewModel()
        viewModel.pull()
        assertEquals(LeagueTabUiState.NoMyPlayer, viewModel.uiState.value)

        data.selection.value = UserSelection.MyPlayer("p1")
        viewModel.pull()
        assertEquals(LeagueTabUiState.NoTeam(playerId = "p1", playerName = "Anna"), viewModel.uiState.value)

        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnTheSingleLeagueDoesNothingBecauseItsOwnScreenPulls() = runTest {
        data.selection.value = UserSelection.MyPlayer("p1")
        data.lineups = mapOf("t1" to lineup(anna))
        val viewModel = viewModel()

        viewModel.pull()

        assertEquals(LeagueTabUiState.League(leagueId = "l1", teamId = "t1"), viewModel.uiState.value)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aSecondPullWhileOneRunsIsIgnored() = runTest {
        givenTwoTeams()
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        data.forcedStandingsGate = gate

        viewModel.pull()
        viewModel.pull()
        gate.complete(Unit)

        assertEquals(1 + 2 + 2 * 3, data.forcedReads)
        assertEquals(1, pulls().size)
    }

    @Test
    fun aChangeOfMyPlayerAfterAPullShowsTheNewPlayersTeams() = runTest {
        givenTwoTeams()
        data.lineups = data.lineups + ("t3" to lineup(bea)) + ("t4" to lineup(bea))
        data.teams = data.teams + listOf(Team("t3", "Olympic 3", "c1", "l1"), Team("t4", "Olympic 4", "c1", "l2"))
        val viewModel = viewModel()
        viewModel.pull()

        data.selection.value = UserSelection.MyPlayer("p2")

        assertEquals(listOf("t3", "t4"), viewModel.teams().teams.map { it.team.id })
    }
}
