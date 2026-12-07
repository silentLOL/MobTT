package at.stefanirndorfer.mobtt.feature.club.impl.presentation.club

import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.GetClubOverviewUseCase
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.ListAssociationClubsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListAssociationsUseCase
import at.stefanirndorfer.mobtt.domain.club.Team
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.RememberPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.FakeClubData
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.club.models.ClubAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.club.models.ClubSource
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.club.models.ClubUiState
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
class ClubViewModelTest {
    private val data = FakeClubData()
    private val analytics = RecordingAnalyticsTracker()
    private val snackbar = SnackbarController()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(source: ClubSource = ClubSource.Specific("c1")): ClubViewModel {
        val viewModel = ClubViewModel(
            source = source,
            observeUserContext = ObserveUserContextUseCase(data, data, data, data),
            getClubOverview = GetClubOverviewUseCase(data, data, data, data, data),
            observeFavorites = ObserveFavoritesUseCase(data),
            addFavorite = AddFavoriteUseCase(data, data),
            removeFavorite = RemoveFavoriteUseCase(data),
            rememberPlayer = RememberPlayerUseCase(data),
            listAssociations = ListAssociationsUseCase(data),
            listAssociationClubs = ListAssociationClubsUseCase(data),
            snackbar = snackbar,
            analytics = analytics,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun unavailableDataShowsErrorAndRetryRecovers() = runTest {
        data.unavailable = true
        val viewModel = viewModel()
        assertEquals(ClubUiState.Error, viewModel.uiState.value)

        data.unavailable = false
        viewModel.onAction(ClubAction.RetryClicked)

        assertIs<ClubUiState.Content>(viewModel.uiState.value)
    }

    @Test
    fun noConnectionShowsTheErrorAndOneSnackbarAndEvent() = runTest {
        data.unavailable = true
        data.offline = true

        val viewModel = viewModel()

        assertEquals(ClubUiState.Error, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "club"))), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun aFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        data.unavailable = true

        viewModel()

        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun theSnackbarRetryReloadsTheClub() = runTest {
        data.unavailable = true
        data.offline = true
        val viewModel = viewModel()

        data.unavailable = false
        snackbar.messages.single().onAction?.invoke()

        assertIs<ClubUiState.Content>(viewModel.uiState.value)
    }

    @Test
    fun noConnectionWhileThePickerLoadsShowsOneSnackbarWithoutAnAction() = runTest {
        data.unavailable = true
        data.offline = true
        val viewModel = viewModel(source = ClubSource.Mine)

        viewModel.onAction(ClubAction.AssociationRowClicked)

        assertEquals(true, snackbar.messages.any { it == SnackbarMessage.noConnection(onRetry = null) })
    }

    @Test
    fun retryWhileStillUnavailableStaysOnError() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.onAction(ClubAction.RetryClicked)

        assertEquals(ClubUiState.Error, viewModel.uiState.value)
    }

    @Test
    fun aClubWithoutTeamsIsContentNotAnError() = runTest {
        data.teams = emptyList()
        val viewModel = viewModel()

        val state = assertIs<ClubUiState.Content>(viewModel.uiState.value)
        assertTrue(state.overview.teams.isEmpty())
    }

    @Test
    fun aClubThatIsNotFavoriteShowsAsNotFavorite() = runTest {
        val viewModel = viewModel()

        assertFalse(assertIs<ClubUiState.Content>(viewModel.uiState.value).isFavorite)
    }

    @Test
    fun tappingTheStarAddsTheClubAsFavoriteAndTappingAgainRemovesIt() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ClubAction.FavoriteClicked)
        assertEquals(setOf<Favorite>(Favorite.Club("c1")), data.favorites.value)
        assertTrue(assertIs<ClubUiState.Content>(viewModel.uiState.value).isFavorite)

        viewModel.onAction(ClubAction.FavoriteClicked)
        assertEquals(emptySet(), data.favorites.value)
        assertFalse(assertIs<ClubUiState.Content>(viewModel.uiState.value).isFavorite)
    }

    @Test
    fun aClubAlreadyFavoriteShowsAsFavoriteAndOtherFavoritesStayUntouched() = runTest {
        data.favorites.value = setOf(Favorite.Club("c1"), Favorite.Team("t1"))
        val viewModel = viewModel()
        assertTrue(assertIs<ClubUiState.Content>(viewModel.uiState.value).isFavorite)

        viewModel.onAction(ClubAction.FavoriteClicked)

        assertEquals(setOf<Favorite>(Favorite.Team("t1")), data.favorites.value)
    }

    @Test
    fun tappingTheStarWithoutContentChangesNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.onAction(ClubAction.FavoriteClicked)

        assertEquals(emptySet(), data.favorites.value)
    }

    @Test
    fun withoutAClubTheTabOffersTheAssociationAndClubPicker() = runTest {
        val viewModel = viewModel(ClubSource.Mine)

        val state = assertIs<ClubUiState.NoClub>(viewModel.uiState.value)
        assertEquals(null, state.picker.association)
    }

    @Test
    fun pickingAClubInTheTabShowsItWithoutSavingItAsMyClub() = runTest {
        val viewModel = viewModel(ClubSource.Mine)

        viewModel.onAction(ClubAction.AssociationRowClicked)
        viewModel.onAction(ClubAction.PickerEntryClicked("a1"))
        viewModel.onAction(ClubAction.ClubRowClicked)
        viewModel.onAction(ClubAction.PickerEntryClicked("c1"))

        assertEquals("c1", assertIs<ClubUiState.Content>(viewModel.uiState.value).overview.club.id)
        assertEquals(emptyList(), data.saved)
    }

    @Test
    fun reportsTheScreenViewTheFavoriteAndTheDetailsOpened() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ClubAction.FavoriteClicked)
        viewModel.onAction(ClubAction.TeamClicked("t1"))
        viewModel.onAction(ClubAction.PlayerClicked(LineupPlayer("p1", "Anna Gruber")))

        assertEquals(
            listOf(
                LoggedEvent("screen_view", mapOf("firebase_screen" to "club", "firebase_screen_class" to "club")),
                LoggedEvent("favorite_toggled", mapOf("kind" to "club", "enabled" to "true")),
                LoggedEvent("detail_opened", mapOf("kind" to "team", "from" to "club")),
                LoggedEvent("detail_opened", mapOf("kind" to "player", "from" to "club")),
            ),
            analytics.events,
        )
    }

    private fun ClubViewModel.pull() = onAction(ClubAction.RefreshRequested)

    private fun ClubViewModel.content() = assertIs<ClubUiState.Content>(uiState.value)

    private fun pulls() = analytics.events.filter { it.name == "pull_to_refresh" }

    @Test
    fun aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() = runTest {
        val viewModel = viewModel()
        val before = viewModel.content()
        val gate = CompletableDeferred<Unit>()
        data.forcedClubGate = gate

        viewModel.pull()

        assertTrue(viewModel.content().isRefreshing)
        assertEquals(before.overview, viewModel.content().overview)
        gate.complete(Unit)
        assertFalse(viewModel.content().isRefreshing)
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "club", "result" to "success"))), pulls())
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPullReplacesTheOldDataWithTheFreshData() = runTest {
        val viewModel = viewModel()

        data.club = Club("c1", "TTC Olympic Linz", "a1")
        data.teams = data.teams + Team("t2", "Olympic 2", "c1", "l1")
        viewModel.pull()

        assertEquals("TTC Olympic Linz", viewModel.content().overview.club.name)
        assertEquals(listOf("t1", "t2"), viewModel.content().overview.teams.map { it.team.id })
    }

    @Test
    fun aPullReadsTheClubItsLineupsAndItsLeagueFromXttvAgain() = runTest {
        val viewModel = viewModel()

        viewModel.pull()

        // The Club, the lineup of its one Team, and that Team's League standings and Fixtures.
        assertEquals(4, data.forcedReads)
    }

    @Test
    fun aPullKeepsTheFavoriteStar() = runTest {
        data.favorites.value = setOf(Favorite.Club("c1"))
        val viewModel = viewModel()

        viewModel.pull()

        assertTrue(viewModel.content().isFavorite)
    }

    @Test
    fun aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() = runTest {
        val viewModel = viewModel()
        val before = viewModel.content()
        data.unavailable = true
        data.offline = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "club", "result" to "failure"))), pulls())
    }

    @Test
    fun aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() = runTest {
        val viewModel = viewModel()
        val before = viewModel.content()
        data.unavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertTrue(analytics.events.none { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "club", "result" to "failure"))), pulls())
    }

    @Test
    fun aFailedPullCanBePulledAgainAtOnce() = runTest {
        val viewModel = viewModel()
        data.unavailable = true
        viewModel.pull()
        assertFalse(viewModel.content().isRefreshing)

        data.unavailable = false
        data.club = Club("c1", "TTC Olympic Linz", "a1")
        viewModel.pull()

        assertEquals("TTC Olympic Linz", viewModel.content().overview.club.name)
    }

    @Test
    fun theOfflineSnackbarOfAPullRetriesThePull() = runTest {
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true
        viewModel.pull()

        data.unavailable = false
        data.club = Club("c1", "TTC Olympic Linz", "a1")
        snackbar.messages.single().onAction?.invoke()

        assertEquals("TTC Olympic Linz", viewModel.content().overview.club.name)
    }

    @Test
    fun aPullWhileLoadingDoesNothing() = runTest {
        data.standingsGate = CompletableDeferred()
        val viewModel = viewModel()
        assertEquals(ClubUiState.Loading, viewModel.uiState.value)

        viewModel.pull()

        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnTheErrorScreenDoesNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.pull()

        assertEquals(ClubUiState.Error, viewModel.uiState.value)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnThePickerDoesNothing() = runTest {
        val viewModel = viewModel(ClubSource.Mine)

        viewModel.pull()

        assertIs<ClubUiState.NoClub>(viewModel.uiState.value)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aSecondPullWhileOneRunsIsIgnored() = runTest {
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        data.forcedClubGate = gate

        viewModel.pull()
        viewModel.pull()
        gate.complete(Unit)

        assertEquals(4, data.forcedReads)
        assertEquals(1, pulls().size)
    }

    @Test
    fun retryAfterAPullReloadsFromTheCache() = runTest {
        val viewModel = viewModel()
        data.club = Club("c1", "TTC Olympic Linz", "a1")
        viewModel.pull()

        data.club = Club("c1", "TTC Olympic", "a1")
        viewModel.onAction(ClubAction.RetryClicked)

        assertEquals("TTC Olympic", viewModel.content().overview.club.name)
    }
}
