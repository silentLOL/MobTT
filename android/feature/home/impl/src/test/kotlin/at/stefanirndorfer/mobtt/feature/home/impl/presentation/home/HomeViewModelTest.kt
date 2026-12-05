package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home

import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.SearchEvents
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryLoadFailure
import at.stefanirndorfer.mobtt.core.ui.directory.models.PlayerStep
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureDetail
import at.stefanirndorfer.mobtt.domain.club.FixtureRepository
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.domain.club.League
import at.stefanirndorfer.mobtt.domain.club.LeagueRepository
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.ListAssociationsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListLeaguesUseCase
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import at.stefanirndorfer.mobtt.domain.club.SearchClubsUseCase
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.domain.club.Team
import at.stefanirndorfer.mobtt.domain.club.TeamRepository
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.FavoritesRepository
import at.stefanirndorfer.mobtt.domain.user.GetHomeNextFixtureUseCase
import at.stefanirndorfer.mobtt.domain.user.HomeNextFixture
import at.stefanirndorfer.mobtt.domain.user.ListLeaguePlayersUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveHomeFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveResolvedFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.RefreshHomeUseCase
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.ResolvedFavorite
import at.stefanirndorfer.mobtt.domain.user.UserSelection
import at.stefanirndorfer.mobtt.domain.user.UserSelectionRepository
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeAction
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeEvent
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeSelectionUi
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.NextFixtureLineUi
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.advanceTimeBy
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/** XTTV stand-in: every read throws [DataUnavailable] while [unavailable] is set. */
private class FakeData :
    ClubRepository,
    AssociationRepository,
    TeamRepository,
    LeagueRepository,
    FixtureRepository,
    PlayerRepository,
    UserSelectionRepository,
    FavoritesRepository {
    var unavailable = false
    var offline = false
    var teams = listOf(Team("t1", "Olympic 1", "c1", "l1"))

    /** What XTTV answers now and what the cache holds: a forced read copies the first into the second, like XttvApi. */
    var freshClubName = "TTC Olympic"
    private var cachedClubName = "TTC Olympic"
    var forcedReads = 0

    /** A forced read waits for this before it answers. */
    var forcedGate: CompletableDeferred<Unit>? = null

    /** An unforced club read waits for this before it answers, which keeps Home loading. */
    var passiveGate: CompletableDeferred<Unit>? = null

    private suspend fun forced(forceRefresh: Boolean) {
        if (!forceRefresh) {
            passiveGate?.await()
            return
        }
        forcedReads++
        forcedGate?.await()
        if (unavailable) {
            read(Unit)
        }
        cachedClubName = freshClubName
    }

    private fun <T> read(value: T): T {
        if (unavailable) {
            throw when {
                offline -> NoConnection("No connection")
                else -> DataUnavailable("XTTV unreachable")
            }
        }
        return value
    }

    override suspend fun getClub(id: String, forceRefresh: Boolean): Club? {
        forced(forceRefresh)
        return read(Club("c1", cachedClubName, "a1").takeIf { it.id == id })
    }

    override suspend fun searchClubs(query: String): List<Club> = read(listOf(Club("c1", cachedClubName, "a1")))

    override suspend fun getAssociation(id: String): Association? = read(Association("a1", "WTTV", "WTTV"))

    override suspend fun getAssociations(): List<Association> = read(listOf(Association("a1", "WTTV", "WTTV")))

    override suspend fun getTeam(id: String, forceRefresh: Boolean): Team? {
        forced(forceRefresh)
        return read(teams.firstOrNull { it.id == id })
    }

    override suspend fun getTeams(clubId: String, forceRefresh: Boolean): List<Team> = read(teams)

    override suspend fun getLineup(teamId: String, forceRefresh: Boolean): List<LineupPlayer> = read(emptyList())

    override suspend fun getLeague(id: String): League? = read(League(id, "Liga"))

    override suspend fun getLeagues(associationId: String): List<League> = read(listOf(League("l1", "Liga")))

    override suspend fun getStandings(leagueId: String, forceRefresh: Boolean): List<Standing> = read(emptyList())

    /** The Fixtures each Team plays; a Team without an entry has none. */
    var fixtures = mapOf<String, List<Fixture>>()

    /** An unforced Fixture read waits for this before it answers, which keeps the Next Fixture lines loading. */
    var fixtureGate: CompletableDeferred<Unit>? = null

    /** Reading these Teams' Fixtures fails, whatever the flags say. */
    var failingFixtureTeams = setOf<String>()

    override suspend fun getFixtures(teamId: String, forceRefresh: Boolean): List<Fixture> {
        if (!forceRefresh) {
            fixtureGate?.await()
        }
        if (teamId in failingFixtureTeams) {
            throw DataUnavailable("Fixtures unreachable")
        }
        return read(fixtures[teamId].orEmpty())
    }

    override suspend fun getLeagueFixtures(leagueId: String, forceRefresh: Boolean): List<Fixture> = read(emptyList())

    override suspend fun getFixtureDetail(fixtureId: String, forceRefresh: Boolean): FixtureDetail? = read(null)

    override suspend fun getPlayer(id: String): Player? = read(Player("p1", "Anna Gruber", "c1").takeIf { it.id == id })

    var leaguePlayerReads = 0

    override suspend fun getLeaguePlayers(leagueId: String): List<Player> {
        leaguePlayerReads++
        return read(listOf(Player("p1", "Anna Gruber", "c1"), Player("p2", "Jakob Irndorfer", "c1")))
    }

    private val selection = MutableStateFlow<UserSelection>(UserSelection.MyClub("c1"))

    override fun observeSelection(): Flow<UserSelection> = selection

    override suspend fun saveSelection(selection: UserSelection) {
        this.selection.value = selection
    }

    val favorites = MutableStateFlow<Set<Favorite>>(emptySet())

    override fun observeFavorites(): Flow<Set<Favorite>> = favorites

    override suspend fun add(favorite: Favorite) {
        favorites.value += favorite
    }

    override suspend fun remove(favorite: Favorite) {
        favorites.value -= favorite
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val data = FakeData()
    private val analytics = RecordingAnalyticsTracker()
    private val snackbar = SnackbarController()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(): HomeViewModel {
        val userContext = ObserveUserContextUseCase(data, data, data, data)
        val homeFavorites = ObserveHomeFavoritesUseCase(ObserveResolvedFavoritesUseCase(data, data, data, data, data), data)
        val nextFixture = GetHomeNextFixtureUseCase(data, data, data, data)
        val viewModel = HomeViewModel(
            observeUserContext = userContext,
            observeHomeFavorites = homeFavorites,
            getHomeNextFixture = nextFixture,
            refreshHome = RefreshHomeUseCase(userContext, homeFavorites, nextFixture),
            observeFavorites = ObserveFavoritesUseCase(data),
            addFavorite = AddFavoriteUseCase(data, data),
            removeFavorite = RemoveFavoriteUseCase(data),
            searchClubs = SearchClubsUseCase(data),
            listAssociations = ListAssociationsUseCase(data),
            listLeagues = ListLeaguesUseCase(data),
            listLeaguePlayers = ListLeaguePlayersUseCase(data, data),
            snackbar = snackbar,
            analytics = analytics,
        )
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun noConnectionShowsOneSnackbarWithoutAnActionAndOneEvent() = runTest {
        data.unavailable = true
        data.offline = true

        val viewModel = viewModel()

        assertEquals(HomeSelectionUi.Unavailable, viewModel.uiState.value.selection)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = null)), snackbar.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "home"))), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun aFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        data.unavailable = true

        viewModel()

        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun noConnectionWhileTheFavoritePickerSearchesShowsTheSnackbar() = runTest {
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true

        viewModel.onAction(HomeAction.AddFavoriteClicked)

        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = null)), snackbar.messages)
        assertEquals(DirectoryLoadFailure.NoConnection, viewModel.uiState.value.picker?.failure)
    }

    @Test
    fun aPickerSearchThatFailsForAnotherReasonSaysSoWithoutASnackbar() = runTest {
        val viewModel = viewModel()
        data.unavailable = true

        viewModel.onAction(HomeAction.AddFavoriteClicked)

        assertEquals(DirectoryLoadFailure.Unavailable, viewModel.uiState.value.picker?.failure)
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPickerThatLoadedHasNoFailure() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(HomeAction.AddFavoriteClicked)

        assertNull(viewModel.uiState.value.picker?.failure)
    }

    @Test
    fun unavailableDataDoesNotAskTheUserToChooseAgain() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        assertEquals(HomeSelectionUi.Unavailable, viewModel.uiState.value.selection)
    }

    @Test
    fun addingAClubFromThePickerShowsItAsAResolvedFavoriteAndMarksItSelected() = runTest {
        data.saveSelection(UserSelection.None)
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)

        viewModel.onAction(HomeAction.PickerClubClicked("c1"))

        val state = viewModel.uiState.value
        assertEquals(listOf(ResolvedFavorite(Favorite.Club("c1"), "TTC Olympic", "WTTV")), state.favorites)
        assertTrue(state.picker!!.clubs.single().selected)
    }

    @Test
    fun clickingASelectedPickerEntryAgainRemovesTheFavorite() = runTest {
        data.saveSelection(UserSelection.None)
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)
        viewModel.onAction(HomeAction.PickerClubClicked("c1"))

        viewModel.onAction(HomeAction.PickerClubClicked("c1"))

        val state = viewModel.uiState.value
        assertTrue(state.favorites.isEmpty())
        assertTrue(state.picker!!.clubs.none { it.selected })
    }

    @Test
    fun aFavoriteThatCannotBeResolvedIsLeftOut() = runTest {
        data.add(Favorite.Club("gone"))
        val viewModel = viewModel()

        assertTrue(viewModel.uiState.value.favorites.isEmpty())
    }

    @Test
    fun dismissingThePickerClosesItAndKeepsTheFavorites() = runTest {
        data.saveSelection(UserSelection.None)
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)
        viewModel.onAction(HomeAction.PickerClubClicked("c1"))

        viewModel.onAction(HomeAction.PickerDismissed)

        val state = viewModel.uiState.value
        assertNull(state.picker)
        assertEquals(1, state.favorites.size)
    }

    @Test
    fun unavailableSearchLeavesThePickerOpenAndEmpty() = runTest {
        val viewModel = viewModel()
        data.unavailable = true

        viewModel.onAction(HomeAction.AddFavoriteClicked)

        val picker = viewModel.uiState.value.picker!!
        assertTrue(picker.clubs.isEmpty())
        assertTrue(picker.entries.isEmpty())
    }

    @Test
    fun browsingPlayersDrillsFromAssociationToLeagueToPlayersAndTogglesAFavorite() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)

        viewModel.onAction(HomeAction.PickerBrowsePlayersClicked)
        assertEquals(PlayerStep.ASSOCIATION, viewModel.uiState.value.picker!!.step)
        assertEquals(listOf("a1"), viewModel.uiState.value.picker!!.entries.map { it.id })

        viewModel.onAction(HomeAction.PickerPlayerClicked("a1"))
        assertEquals(PlayerStep.LEAGUE, viewModel.uiState.value.picker!!.step)
        assertEquals("WTTV", viewModel.uiState.value.picker!!.breadcrumb)

        viewModel.onAction(HomeAction.PickerPlayerClicked("l1"))
        val players = viewModel.uiState.value.picker!!
        assertEquals(PlayerStep.PLAYER, players.step)
        assertEquals("WTTV › Liga", players.breadcrumb)
        assertEquals(listOf("p1", "p2"), players.entries.map { it.id })

        viewModel.onAction(HomeAction.PickerPlayerClicked("p2"))

        assertEquals(setOf(Favorite.Player("p2")), data.observeFavorites().first())
        assertEquals(listOf("p2"), viewModel.uiState.value.picker!!.entries.filter { it.selected }.map { it.id })
    }

    @Test
    fun theQueryFiltersTheCurrentStepLocallyWithoutReadingXttvAgain() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)
        viewModel.onAction(HomeAction.PickerBrowsePlayersClicked)
        viewModel.onAction(HomeAction.PickerPlayerClicked("a1"))
        viewModel.onAction(HomeAction.PickerPlayerClicked("l1"))
        assertEquals(1, data.leaguePlayerReads)

        viewModel.onAction(HomeAction.PickerQueryChanged("irn"))
        viewModel.onAction(HomeAction.PickerQueryChanged("irndorfer"))

        assertEquals(listOf("p2"), viewModel.uiState.value.picker!!.entries.map { it.id })
        assertEquals(1, data.leaguePlayerReads)
    }

    @Test
    fun backGoesUpOneStepClearingTheQueryThenReturnsToClubsThenDismisses() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)
        viewModel.onAction(HomeAction.PickerBrowsePlayersClicked)
        viewModel.onAction(HomeAction.PickerPlayerClicked("a1"))
        viewModel.onAction(HomeAction.PickerQueryChanged("zzz"))

        viewModel.onAction(HomeAction.PickerBackClicked)
        assertEquals(PlayerStep.ASSOCIATION, viewModel.uiState.value.picker!!.step)
        assertEquals("", viewModel.uiState.value.picker!!.query)

        viewModel.onAction(HomeAction.PickerBackClicked)
        assertNull(viewModel.uiState.value.picker!!.step)
        assertEquals(listOf("c1"), viewModel.uiState.value.picker!!.clubs.map { it.id })

        viewModel.onAction(HomeAction.PickerBackClicked)
        assertNull(viewModel.uiState.value.picker)
    }

    @Test
    fun tappingATeamFavoriteOpensThatTeam() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<HomeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.onAction(HomeAction.FavoriteTeamClicked("t1"))

        assertEquals(listOf<HomeEvent>(HomeEvent.OpenTeam("t1")), events)
    }

    @Test
    fun tappingAPlayerFavoriteOpensThatPlayer() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<HomeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.onAction(HomeAction.FavoritePlayerClicked("p1"))

        assertEquals(listOf<HomeEvent>(HomeEvent.OpenPlayer("p1")), events)
    }

    @Test
    fun tappingThePlayerHeroOpensThatPlayer() = runTest {
        data.saveSelection(UserSelection.MyPlayer("p1"))
        val viewModel = viewModel()
        val events = mutableListOf<HomeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        assertEquals(HomeSelectionUi.Player("Anna Gruber", "TTC Olympic", "WTTV", "p1"), viewModel.uiState.value.selection)
        viewModel.onAction(HomeAction.HeroPlayerClicked("p1"))

        assertEquals(listOf<HomeEvent>(HomeEvent.OpenPlayer("p1")), events)
    }

    @Test
    fun tappingTheClubHeroOpensThatClub() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<HomeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.onAction(HomeAction.HeroClubClicked("c1"))

        assertEquals(listOf<HomeEvent>(HomeEvent.OpenClub("c1")), events)
    }

    @Test
    fun aTeamFavoriteIsListedWithItsClub() = runTest {
        data.favorites.value = setOf(Favorite.Team("t1"))
        val viewModel = viewModel()

        assertEquals(listOf(ResolvedFavorite(Favorite.Team("t1"), "Olympic 1", "TTC Olympic")), viewModel.uiState.value.favorites)
    }

    @Test
    fun theHeroIsAbsentFromTheFavoritesListAndReturnsWhenTheHeroChanges() = runTest {
        data.favorites.value = setOf(Favorite.Club("c1"), Favorite.Team("t1"))
        val viewModel = viewModel()
        assertEquals(listOf(Favorite.Team("t1")), viewModel.uiState.value.favorites.map { it.favorite })

        data.saveSelection(UserSelection.None)

        assertEquals(setOf<Favorite>(Favorite.Club("c1"), Favorite.Team("t1")), viewModel.uiState.value.favorites.map { it.favorite }.toSet())
        assertEquals(setOf<Favorite>(Favorite.Club("c1"), Favorite.Team("t1")), data.favorites.value)
    }

    @Test
    fun theChoosePromptOffersPlayerAndClubAsSeparateWays() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(HomeAction.ChoosePlayerClicked)
        assertEquals(HomeEvent.OpenChoosePlayer, viewModel.events.first())

        viewModel.onAction(HomeAction.ChooseClubClicked)
        assertEquals(HomeEvent.OpenChooseClub, viewModel.events.first())
    }

    @Test
    fun reportsTheScreenViewAndTheDetailsOpenedFromHome() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(HomeAction.HeroPlayerClicked("p1"))
        viewModel.onAction(HomeAction.FavoriteTeamClicked("t1"))

        assertEquals(
            listOf(
                LoggedEvent("screen_view", mapOf("firebase_screen" to "home", "firebase_screen_class" to "home")),
                LoggedEvent("detail_opened", mapOf("kind" to "player", "from" to "home")),
                LoggedEvent("detail_opened", mapOf("kind" to "team", "from" to "home")),
            ),
            analytics.events,
        )
    }

    @Test
    fun togglingAFavoriteInThePickerReportsItsKindAndId() = runTest {
        data.saveSelection(UserSelection.None)
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)

        viewModel.onAction(HomeAction.PickerClubClicked("c1"))
        viewModel.onAction(HomeAction.PickerClubClicked("c1"))

        assertEquals(
            listOf(
                LoggedEvent("favorite_toggled", mapOf("kind" to "club", "enabled" to "true")),
                LoggedEvent("favorite_toggled", mapOf("kind" to "club", "enabled" to "false")),
            ),
            analytics.events.drop(1),
        )
    }

    @Test
    fun searchReportsTheQueryLengthOnceTypingPausesAndNeverTheText() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)

        viewModel.onAction(HomeAction.PickerQueryChanged("o"))
        viewModel.onAction(HomeAction.PickerQueryChanged("olympic"))
        advanceTimeBy(SearchEvents.SETTLE_MILLIS + 1)

        assertEquals(
            listOf(LoggedEvent("search_performed", mapOf("screen" to "home", "query_length" to 7L))),
            analytics.events.drop(1),
        )
    }

    private fun HomeViewModel.pull() = onAction(HomeAction.RefreshRequested)

    private fun pulls() = analytics.events.filter { it.name == "pull_to_refresh" }

    private fun pull(result: String) = LoggedEvent("pull_to_refresh", mapOf("screen" to "home", "result" to result))

    @Test
    fun aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() = runTest {
        data.add(Favorite.Team("t1"))
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        data.forcedGate = gate

        viewModel.pull()

        val during = viewModel.uiState.value
        assertTrue(during.isRefreshing)
        assertEquals(HomeSelectionUi.Club("TTC Olympic", "WTTV", "c1"), during.selection)
        assertEquals(1, during.favorites.size)
        gate.complete(Unit)
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals(during.copy(isRefreshing = false), viewModel.uiState.value)
        assertEquals(listOf(pull("success")), pulls())
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPullReplacesTheHeroAndTheFavoritesWithFreshReads() = runTest {
        data.add(Favorite.Team("t1"))
        val viewModel = viewModel()

        data.freshClubName = "TTC Olympic Wien"
        viewModel.pull()

        val state = viewModel.uiState.value
        assertEquals(HomeSelectionUi.Club("TTC Olympic Wien", "WTTV", "c1"), state.selection)
        assertEquals(listOf("TTC Olympic Wien"), state.favorites.map { it.detail })
        assertTrue(data.forcedReads > 0)
    }

    @Test
    fun favoritesChangedAfterAPullStillShow() = runTest {
        data.saveSelection(UserSelection.None)
        val viewModel = viewModel()
        viewModel.pull()

        data.add(Favorite.Club("c1"))

        assertEquals(listOf(Favorite.Club("c1")), viewModel.uiState.value.favorites.map { it.favorite })
    }

    @Test
    fun aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() = runTest {
        data.add(Favorite.Team("t1"))
        val viewModel = viewModel()
        val before = viewModel.uiState.value
        data.freshClubName = "Changed"
        data.unavailable = true
        data.offline = true

        viewModel.pull()

        assertEquals(before, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(listOf(pull("failure")), pulls())
    }

    @Test
    fun aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() = runTest {
        data.add(Favorite.Team("t1"))
        val viewModel = viewModel()
        val before = viewModel.uiState.value
        data.unavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertTrue(analytics.events.none { it.name == "no_connection_shown" })
        assertEquals(listOf(pull("failure")), pulls())
    }

    @Test
    fun theOfflineSnackbarOfAPullRetriesThePull() = runTest {
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true
        viewModel.pull()

        data.unavailable = false
        data.freshClubName = "TTC Olympic Wien"
        snackbar.messages.single().onAction?.invoke()

        assertEquals(HomeSelectionUi.Club("TTC Olympic Wien", "WTTV", "c1"), viewModel.uiState.value.selection)
    }

    @Test
    fun aPullWhileLoadingDoesNothing() = runTest {
        val gate = CompletableDeferred<Unit>()
        data.passiveGate = gate
        val viewModel = viewModel()
        assertTrue(viewModel.uiState.value.isLoading)

        viewModel.pull()

        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
        assertEquals(emptyList(), snackbar.messages)
        gate.complete(Unit)
    }

    @Test
    fun aPullWithAnOpenPickerLeavesThePickerAlone() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(HomeAction.AddFavoriteClicked)
        val picker = viewModel.uiState.value.picker

        viewModel.pull()

        assertEquals(picker, viewModel.uiState.value.picker)
    }

    @Test
    fun aSecondPullWhileOneRunsIsIgnored() = runTest {
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        data.forcedGate = gate

        viewModel.pull()
        val reads = data.forcedReads
        viewModel.pull()
        gate.complete(Unit)

        assertEquals(reads, data.forcedReads)
        assertEquals(1, pulls().size)
    }

    private fun fixture(id: String, teamId: String = "t1", startsAt: Long = 1_800_000_000) = Fixture(
        id = id,
        homeTeamId = teamId,
        homeTeamName = "Olympic 1",
        awayTeamId = "other",
        awayTeamName = "SK Wien 1",
        startsAt = Instant.fromEpochSeconds(startsAt),
        venue = null,
        status = FixtureStatus.Scheduled,
    )

    private fun scheduled(fixture: Fixture) = NextFixture.Scheduled(fixture, "SK Wien 1", isHome = true)

    private fun loaded(fixture: Fixture, teamName: String? = null, clubName: String? = null) = NextFixtureLineUi.Loaded(HomeNextFixture(scheduled(fixture), teamName, clubName))

    private fun HomeViewModel.line(card: Favorite) = uiState.value.nextFixtures[card]

    @Test
    fun theClubHeroShowsTheClubsNextFixtureWithTheTeamThatPlaysIt() = runTest {
        val f = fixture("f1")
        data.fixtures = mapOf("t1" to listOf(f))

        val viewModel = viewModel()

        assertEquals(loaded(f, teamName = "Olympic 1"), viewModel.line(Favorite.Club("c1")))
    }

    @Test
    fun thePlayerHeroShowsTheClubsNextFixtureNamingTheTeamAndTheClub() = runTest {
        val f = fixture("f1")
        data.fixtures = mapOf("t1" to listOf(f))
        data.saveSelection(UserSelection.MyPlayer("p1"))

        val viewModel = viewModel()

        assertEquals(loaded(f, teamName = "Olympic 1", clubName = "TTC Olympic"), viewModel.line(Favorite.Player("p1")))
    }

    @Test
    fun everyFavoriteKindShowsItsOwnLine() = runTest {
        val f = fixture("f1")
        data.fixtures = mapOf("t1" to listOf(f))
        data.saveSelection(UserSelection.None)
        data.favorites.value = setOf(Favorite.Team("t1"), Favorite.Club("c1"), Favorite.Player("p1"))

        val viewModel = viewModel()

        assertEquals(loaded(f), viewModel.line(Favorite.Team("t1")))
        assertEquals(loaded(f, teamName = "Olympic 1"), viewModel.line(Favorite.Club("c1")))
        assertEquals(loaded(f, teamName = "Olympic 1", clubName = "TTC Olympic"), viewModel.line(Favorite.Player("p1")))
    }

    @Test
    fun aTeamWithNoFixtureLeftShowsAFreeWeek() = runTest {
        data.saveSelection(UserSelection.None)
        data.favorites.value = setOf(Favorite.Team("t1"))

        val viewModel = viewModel()

        assertEquals(NextFixtureLineUi.Loaded(HomeNextFixture(NextFixture.FreeWeek, null, null)), viewModel.line(Favorite.Team("t1")))
    }

    @Test
    fun aLineShowsLoadingUntilItsFixturesArrive() = runTest {
        val f = fixture("f1")
        data.fixtures = mapOf("t1" to listOf(f))
        data.saveSelection(UserSelection.None)
        data.favorites.value = setOf(Favorite.Team("t1"))
        val gate = CompletableDeferred<Unit>()
        data.fixtureGate = gate

        val viewModel = viewModel()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(NextFixtureLineUi.Loading, viewModel.line(Favorite.Team("t1")))
        gate.complete(Unit)
        assertEquals(loaded(f), viewModel.line(Favorite.Team("t1")))
    }

    @Test
    fun aLineThatFailsToLoadIsHiddenWithoutASnackbarAndTheOthersStay() = runTest {
        val f = fixture("f1")
        data.teams = listOf(Team("t1", "Olympic 1", "c1", "l1"), Team("t2", "Olympic 2", "c1", "l1"))
        data.fixtures = mapOf("t1" to listOf(f))
        data.failingFixtureTeams = setOf("t2")
        data.saveSelection(UserSelection.None)
        data.favorites.value = setOf(Favorite.Team("t1"), Favorite.Team("t2"))

        val viewModel = viewModel()

        assertEquals(loaded(f), viewModel.line(Favorite.Team("t1")))
        assertEquals(NextFixtureLineUi.Hidden, viewModel.line(Favorite.Team("t2")))
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aFavoriteAddedLaterLoadsItsOwnLineAndTheLoadedOnesKeepTheirs() = runTest {
        val f = fixture("f1")
        data.fixtures = mapOf("t1" to listOf(f))
        data.saveSelection(UserSelection.None)
        data.favorites.value = setOf(Favorite.Team("t1"))
        val viewModel = viewModel()
        val gate = CompletableDeferred<Unit>()
        data.fixtureGate = gate

        data.favorites.value += Favorite.Club("c1")

        assertEquals(loaded(f), viewModel.line(Favorite.Team("t1")))
        assertEquals(NextFixtureLineUi.Loading, viewModel.line(Favorite.Club("c1")))
        gate.complete(Unit)
        assertEquals(loaded(f, teamName = "Olympic 1"), viewModel.line(Favorite.Club("c1")))
    }

    @Test
    fun tappingTheLineOpensTheFixtureAndReportsIt() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<HomeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.onAction(HomeAction.NextFixtureClicked("f1"))

        assertEquals(listOf<HomeEvent>(HomeEvent.OpenFixture("f1")), events)
        assertEquals(LoggedEvent("detail_opened", mapOf("kind" to "fixture", "from" to "home")), analytics.events.last())
    }

    @Test
    fun tappingTheCardStillOpensTheClubAndNotTheFixture() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<HomeEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect { events += it } }

        viewModel.onAction(HomeAction.HeroClubClicked("c1"))

        assertEquals(listOf<HomeEvent>(HomeEvent.OpenClub("c1")), events)
    }

    @Test
    fun aSuccessfulPullReplacesEveryLine() = runTest {
        val old = fixture("f1")
        val moved = fixture("f2", startsAt = 1_800_100_000)
        data.fixtures = mapOf("t1" to listOf(old))
        data.favorites.value = setOf(Favorite.Team("t1"))
        val viewModel = viewModel()

        data.fixtures = mapOf("t1" to listOf(moved))
        viewModel.pull()

        assertEquals(loaded(moved), viewModel.line(Favorite.Team("t1")))
        assertEquals(loaded(moved, teamName = "Olympic 1"), viewModel.line(Favorite.Club("c1")))
    }

    @Test
    fun aSuccessfulPullShowsALineThatHadFailedToLoad() = runTest {
        val f = fixture("f1")
        data.fixtures = mapOf("t1" to listOf(f))
        data.failingFixtureTeams = setOf("t1")
        val viewModel = viewModel()
        assertEquals(NextFixtureLineUi.Hidden, viewModel.line(Favorite.Club("c1")))

        data.failingFixtureTeams = emptySet()
        viewModel.pull()

        assertEquals(loaded(f, teamName = "Olympic 1"), viewModel.line(Favorite.Club("c1")))
    }

    @Test
    fun aFailedPullKeepsTheOldCardsAndLinesAndShowsTheExistingSnackbar() = runTest {
        val f = fixture("f1")
        data.fixtures = mapOf("t1" to listOf(f))
        data.favorites.value = setOf(Favorite.Team("t1"))
        val viewModel = viewModel()
        val before = viewModel.uiState.value
        data.fixtures = mapOf("t1" to listOf(fixture("f2")))
        data.failingFixtureTeams = setOf("t1")

        viewModel.pull()

        assertEquals(before, viewModel.uiState.value)
        assertEquals(loaded(f), viewModel.line(Favorite.Team("t1")))
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
    }
}
