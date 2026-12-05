package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail

import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.domain.club.GetTeamDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.domain.club.TeamSharing
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.RememberPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.FakeClubData
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamDetailAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamDetailEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamDetailUiState
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamShare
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
import kotlin.test.assertNull
import kotlin.test.assertTrue

@OptIn(ExperimentalCoroutinesApi::class)
class TeamDetailViewModelTest {
    private val data = FakeClubData()
    private val analytics = RecordingAnalyticsTracker()
    private val snackbar = SnackbarController()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private var teamShareEnabled = true
    private var linksHost: String? = null

    private fun TestScope.viewModel(): TeamDetailViewModel {
        val viewModel = TeamDetailViewModel(
            teamId = "t1",
            getTeamDetail = GetTeamDetailUseCase(data, data, data, data),
            observeFavorites = ObserveFavoritesUseCase(data),
            addFavorite = AddFavoriteUseCase(data, data),
            removeFavorite = RemoveFavoriteUseCase(data),
            rememberPlayer = RememberPlayerUseCase(data),
            snackbar = snackbar,
            teamSharing = TeamSharing(teamShareEnabled),
            analytics = analytics,
            links = FixtureLinks(linksHost, sharingEnabled = true),
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun unavailableDataShowsErrorAndRetryRecovers() = runTest {
        data.unavailable = true
        val viewModel = viewModel()
        assertEquals(TeamDetailUiState.Error, viewModel.uiState.value)

        data.unavailable = false
        viewModel.onAction(TeamDetailAction.RetryClicked)

        assertIs<TeamDetailUiState.Content>(viewModel.uiState.value)
    }

    @Test
    fun noConnectionShowsTheErrorAndOneSnackbarAndEvent() = runTest {
        data.unavailable = true
        data.offline = true

        val viewModel = viewModel()

        assertEquals(TeamDetailUiState.Error, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "team_detail"))), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun aFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        data.unavailable = true

        val viewModel = viewModel()

        assertEquals(TeamDetailUiState.Error, viewModel.uiState.value)
        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun theSnackbarRetryReloadsTheTeam() = runTest {
        data.unavailable = true
        data.offline = true
        val viewModel = viewModel()

        data.unavailable = false
        snackbar.messages.single().onAction?.invoke()

        assertIs<TeamDetailUiState.Content>(viewModel.uiState.value)
    }

    @Test
    fun aRetryThatFailsAgainWhileTheSnackbarIsUpAddsNoSecondOne() = runTest {
        data.unavailable = true
        data.offline = true
        val viewModel = viewModel()

        viewModel.onAction(TeamDetailAction.RetryClicked)

        assertEquals(1, snackbar.messages.size)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
    }

    @Test
    fun missingStandingAndLineupAreContentNotAnError() = runTest {
        val viewModel = viewModel()

        val state = assertIs<TeamDetailUiState.Content>(viewModel.uiState.value)
        assertNull(state.detail.standing)
        assertTrue(state.detail.lineup.isEmpty())
    }

    @Test
    fun aTeamThatIsNotFavoriteShowsAsNotFavorite() = runTest {
        val viewModel = viewModel()

        assertFalse(assertIs<TeamDetailUiState.Content>(viewModel.uiState.value).isFavorite)
    }

    @Test
    fun tappingTheStarAddsTheTeamAsFavoriteAndTappingAgainRemovesIt() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(TeamDetailAction.FavoriteClicked)
        assertEquals(setOf<Favorite>(Favorite.Team("t1")), data.favorites.value)
        assertTrue(assertIs<TeamDetailUiState.Content>(viewModel.uiState.value).isFavorite)

        viewModel.onAction(TeamDetailAction.FavoriteClicked)
        assertEquals(emptySet(), data.favorites.value)
        assertFalse(assertIs<TeamDetailUiState.Content>(viewModel.uiState.value).isFavorite)
    }

    @Test
    fun aTeamAlreadyFavoriteShowsAsFavoriteAndOtherFavoritesStayUntouched() = runTest {
        data.favorites.value = setOf(Favorite.Team("t1"), Favorite.Club("c1"))
        val viewModel = viewModel()
        assertTrue(assertIs<TeamDetailUiState.Content>(viewModel.uiState.value).isFavorite)

        viewModel.onAction(TeamDetailAction.FavoriteClicked)

        assertEquals(setOf<Favorite>(Favorite.Club("c1")), data.favorites.value)
    }

    @Test
    fun tappingTheStarWithoutContentChangesNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.onAction(TeamDetailAction.FavoriteClicked)

        assertEquals(emptySet(), data.favorites.value)
    }

    @Test
    fun tappingTheLeagueCardSendsAnOpenLeagueEvent() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<TeamDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(TeamDetailAction.LeagueClicked("l1"))

        assertEquals(listOf<TeamDetailEvent>(TeamDetailEvent.OpenLeague("l1", "t1")), events)
    }

    @Test
    fun tappingALineupPlayerSendsAnOpenPlayerEvent() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<TeamDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }
        val player = LineupPlayer(playerId = "p1", name = "Anna Huber")

        viewModel.onAction(TeamDetailAction.PlayerClicked(player))

        assertEquals(listOf<TeamDetailEvent>(TeamDetailEvent.OpenPlayer(player.playerId)), events)
    }

    @Test
    fun reportsTheScreenViewTheFavoriteAndTheDetailsOpened() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(TeamDetailAction.FavoriteClicked)
        viewModel.onAction(TeamDetailAction.LeagueClicked("l1"))
        viewModel.onAction(TeamDetailAction.PlayerClicked(LineupPlayer(playerId = "p1", name = "Anna Huber")))

        assertEquals(
            listOf(
                LoggedEvent("screen_view", mapOf("firebase_screen" to "team_detail", "firebase_screen_class" to "team_detail")),
                LoggedEvent("favorite_toggled", mapOf("kind" to "team", "enabled" to "true")),
                LoggedEvent("detail_opened", mapOf("kind" to "league", "from" to "team_detail")),
                LoggedEvent("detail_opened", mapOf("kind" to "player", "from" to "team_detail")),
            ),
            analytics.events,
        )
    }

    @Test
    fun aLoadedTeamCanBeSharedOnlyWhileSharingIsOn() = runTest {
        assertTrue(assertIs<TeamDetailUiState.Content>(viewModel().uiState.value).canShare)

        teamShareEnabled = false

        assertFalse(assertIs<TeamDetailUiState.Content>(viewModel().uiState.value).canShare)
    }

    @Test
    fun aTeamThatIsNotLoadedCannotBeShared() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.onAction(TeamDetailAction.ShareClicked)

        assertTrue(analytics.events.none { it.name == "team_share_tapped" })
    }

    @Test
    fun tappingShareSendsTheTeamWithItsLeagueAndPlaceAndLogsIt() = runTest {
        data.standings = listOf(Standing(position = 2, teamId = "t1", teamName = "Olympic 1", played = 6, points = 9))
        val viewModel = viewModel()
        val events = mutableListOf<TeamDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(TeamDetailAction.ShareClicked)

        assertEquals(
            listOf<TeamDetailEvent>(
                TeamDetailEvent.ShareTeam(
                    TeamShare(
                        teamName = "Olympic 1",
                        clubName = "TTC Olympic",
                        leagueName = "Liga",
                        standing = Standing(position = 2, teamId = "t1", teamName = "Olympic 1", played = 6, points = 9),
                        nextFixture = null,
                    ),
                    link = null,
                ),
            ),
            events,
        )
        assertEquals(listOf(LoggedEvent("team_share_tapped", emptyMap())), analytics.events.filter { it.name == "team_share_tapped" })
    }

    @Test
    fun theSharedTeamCarriesItsLinkWhenThereIsALinksDomain() = runTest {
        linksHost = "links.mobtt.example"
        val viewModel = viewModel()
        val events = mutableListOf<TeamDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(TeamDetailAction.ShareClicked)

        assertEquals("https://links.mobtt.example/t/t1", assertIs<TeamDetailEvent.ShareTeam>(events.single()).link)
    }

    @Test
    fun tappingShareWithSharingOffSendsNothingAndLogsNothing() = runTest {
        teamShareEnabled = false
        val viewModel = viewModel()
        val events = mutableListOf<TeamDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(TeamDetailAction.ShareClicked)

        assertTrue(events.isEmpty())
        assertTrue(analytics.events.none { it.name == "team_share_tapped" })
    }

    private fun TeamDetailViewModel.content() = assertIs<TeamDetailUiState.Content>(uiState.value)

    private fun TeamDetailViewModel.pull() = onAction(TeamDetailAction.RefreshRequested)

    private fun pulls() = analytics.events.filter { it.name == "pull_to_refresh" }

    private val standing = Standing(position = 2, teamId = "t1", teamName = "Olympic 1", played = 6, points = 9)
    private val anna = LineupPlayer("p1", "Anna", rcPoints = 1500)

    @Test
    fun aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() = runTest {
        data.standings = listOf(standing)
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel()
        data.forcedStandingsGate = gate

        viewModel.pull()

        assertTrue(viewModel.content().isRefreshing)
        assertEquals(standing, viewModel.content().detail.standing)
        gate.complete(Unit)
        assertFalse(viewModel.content().isRefreshing)
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "team_detail", "result" to "success"))), pulls())
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPullReplacesTheStandingAndTheLineupWithFreshReads() = runTest {
        val viewModel = viewModel()
        assertNull(viewModel.content().detail.standing)

        data.standings = listOf(standing)
        data.lineups = mapOf("t1" to listOf(anna))
        viewModel.pull()

        assertEquals(standing, viewModel.content().detail.standing)
        assertEquals(listOf(anna), viewModel.content().detail.lineup)
        assertEquals(3, data.forcedReads)
    }

    @Test
    fun aPullKeepsTheFavoriteStateAndFavoriteChangesAfterwardsStillShow() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(TeamDetailAction.FavoriteClicked)
        data.standings = listOf(standing)

        viewModel.pull()

        assertTrue(viewModel.content().isFavorite)
        viewModel.onAction(TeamDetailAction.FavoriteClicked)
        assertFalse(viewModel.content().isFavorite)
        assertEquals(standing, viewModel.content().detail.standing)
    }

    @Test
    fun aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() = runTest {
        data.standings = listOf(standing)
        val viewModel = viewModel()
        val before = viewModel.content()
        data.unavailable = true
        data.offline = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "team_detail", "result" to "failure"))), pulls())
    }

    @Test
    fun aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() = runTest {
        data.standings = listOf(standing)
        val viewModel = viewModel()
        val before = viewModel.content()
        data.unavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertTrue(analytics.events.none { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "team_detail", "result" to "failure"))), pulls())
    }

    @Test
    fun theOfflineSnackbarOfAPullRetriesThePull() = runTest {
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true
        viewModel.pull()

        data.unavailable = false
        data.standings = listOf(standing)
        snackbar.messages.single().onAction?.invoke()

        assertEquals(standing, viewModel.content().detail.standing)
    }

    @Test
    fun aPullWhileLoadingDoesNothing() = runTest {
        data.standingsGate = CompletableDeferred()
        val viewModel = viewModel()
        assertEquals(TeamDetailUiState.Loading, viewModel.uiState.value)

        viewModel.pull()

        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnTheErrorScreenDoesNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.pull()

        assertEquals(TeamDetailUiState.Error, viewModel.uiState.value)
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

        assertEquals(3, data.forcedReads)
        assertEquals(1, pulls().size)
    }

    @Test
    fun retryAfterAPullReloadsFromTheCache() = runTest {
        data.standings = listOf(standing)
        val viewModel = viewModel()
        data.standings = emptyList()
        viewModel.pull()
        assertNull(viewModel.content().detail.standing)

        data.standings = listOf(standing)
        viewModel.onAction(TeamDetailAction.RetryClicked)

        assertEquals(standing, viewModel.content().detail.standing)
    }
}
