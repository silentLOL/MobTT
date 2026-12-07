package at.stefanirndorfer.mobtt.feature.players.impl.presentation.players

import at.stefanirndorfer.mobtt.core.analytics.AnalyticsSource
import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.ui.directory.models.AssociationClubSheetKind
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.ListAssociationClubsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListAssociationsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListClubPlayersUseCase
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import at.stefanirndorfer.mobtt.domain.club.Team
import at.stefanirndorfer.mobtt.domain.club.TeamRepository
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.FavoritesRepository
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.RememberPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.SetMyPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.UserSelection
import at.stefanirndorfer.mobtt.domain.user.UserSelectionRepository
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersAction
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersEvent
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersListUi
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersMode
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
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

private class FakeDirectory :
    ClubRepository,
    AssociationRepository,
    TeamRepository,
    PlayerRepository,
    UserSelectionRepository,
    FavoritesRepository {
    val favorites = MutableStateFlow<Set<Favorite>>(emptySet())
    var unavailable = false
    var offline = false
    val clubsWithoutTeams = mutableSetOf<String>()
    val remembered = mutableListOf<Player>()
    val saved = mutableListOf<UserSelection>()

    /** How many reads asked XTTV again. */
    var forcedReads = 0

    /** While set, a forced read of the Club's Teams waits for it. */
    var forcedTeamsGate: CompletableDeferred<Unit>? = null

    /** The lineup of Club c1's Team. */
    var lineupOfC1 = listOf(LineupPlayer("p2", "Zoe Zeller"), LineupPlayer("p1", "Anna Gruber", 1992))

    private val clubs = listOf(Club("c1", "TTC Olympic", "a1"), Club("c2", "Nussdorf TTC", "a1"), Club("c3", "Linz AG", "a2"))

    private fun <T> read(value: T): T {
        if (unavailable) {
            throw when {
                offline -> NoConnection("No connection")
                else -> DataUnavailable("XTTV unreachable")
            }
        }
        return value
    }

    override suspend fun getClub(id: String, forceRefresh: Boolean): Club? = clubs.firstOrNull { it.id == id }

    override suspend fun searchClubs(query: String): List<Club> = clubs

    override suspend fun getAssociation(id: String): Association? = null

    override suspend fun getAssociations(): List<Association> = listOf(Association("a1", "Wiener Verband", "WTTV"), Association("a2", "OÖ Verband", "OÖTTV"))

    override suspend fun getTeam(id: String, forceRefresh: Boolean): Team? = null

    override suspend fun getTeams(clubId: String, forceRefresh: Boolean): List<Team> {
        if (forceRefresh) {
            forcedReads++
            forcedTeamsGate?.await()
        }
        return read(teamsOf(clubId))
    }

    private fun teamsOf(clubId: String) = listOf(Team("t-$clubId", "Team", clubId, "l1")).filter { clubId !in clubsWithoutTeams }

    override suspend fun getLineup(teamId: String, forceRefresh: Boolean): List<LineupPlayer> {
        if (forceRefresh) {
            forcedReads++
        }
        return read(
            if (teamId == "t-c1") {
                lineupOfC1
            } else {
                listOf(LineupPlayer("p3", "Max Mustermann"))
            },
        )
    }

    override suspend fun getPlayer(id: String): Player? = null

    override suspend fun getLeaguePlayers(leagueId: String): List<Player> = emptyList()

    override suspend fun remember(player: Player) {
        remembered += player
    }

    override fun observeFavorites(): Flow<Set<Favorite>> = favorites

    override suspend fun add(favorite: Favorite) = favorites.update { it + favorite }

    override suspend fun remove(favorite: Favorite) = favorites.update { it - favorite }

    override fun observeSelection(): Flow<UserSelection> = flowOf(UserSelection.None)

    override suspend fun saveSelection(selection: UserSelection) {
        saved += selection
    }
}

@OptIn(ExperimentalCoroutinesApi::class)
class PlayersViewModelTest {
    private val data = FakeDirectory()
    private val analytics = RecordingAnalyticsTracker()
    private val snackbar = SnackbarController()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(mode: PlayersMode = PlayersMode.Browse, source: String = AnalyticsSource.HOME) = PlayersViewModel(
        mode = mode,
        source = source,
        listAssociations = ListAssociationsUseCase(data),
        listAssociationClubs = ListAssociationClubsUseCase(data),
        listClubPlayers = ListClubPlayersUseCase(data),
        rememberPlayer = RememberPlayerUseCase(data),
        setMyPlayer = SetMyPlayerUseCase(data, data),
        observeFavorites = ObserveFavoritesUseCase(data),
        addFavorite = AddFavoriteUseCase(data, data),
        snackbar = snackbar,
        analytics = analytics,
    )

    private fun PlayersViewModel.pick(row: PlayersAction, entryId: String) {
        onAction(row)
        onAction(PlayersAction.PickerEntryClicked(entryId))
    }

    private fun PlayersViewModel.pickClub() {
        pick(PlayersAction.AssociationRowClicked, "a1")
        pick(PlayersAction.ClubRowClicked, "c1")
    }

    @Test
    fun theClubRowDoesNothingUntilAnAssociationIsChosen() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayersAction.ClubRowClicked)

        assertNull(viewModel.uiState.value.picker)
        assertEquals(PlayersListUi.PickClub, viewModel.uiState.value.list)
    }

    @Test
    fun theAssociationSheetListsAssociationsAndChoosingOneClosesIt() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayersAction.AssociationRowClicked)
        val picker = viewModel.uiState.value.picker!!
        assertEquals(AssociationClubSheetKind.ASSOCIATION, picker.kind)
        assertEquals(listOf("a1", "a2"), picker.entries.map { it.id })

        viewModel.onAction(PlayersAction.PickerEntryClicked("a2"))

        assertEquals("OÖTTV", viewModel.uiState.value.association?.name)
        assertNull(viewModel.uiState.value.picker)
    }

    @Test
    fun theClubSheetListsOnlyTheChosenAssociationsClubsAndFilters() = runTest {
        val viewModel = viewModel()
        viewModel.pick(PlayersAction.AssociationRowClicked, "a1")

        viewModel.onAction(PlayersAction.ClubRowClicked)
        assertEquals(listOf("c2", "c1"), viewModel.uiState.value.picker!!.entries.map { it.id })

        viewModel.onAction(PlayersAction.PickerQueryChanged("nuss"))
        assertEquals(listOf("c2"), viewModel.uiState.value.picker!!.entries.map { it.id })
    }

    @Test
    fun choosingAClubLoadsItsPlayersByNameAndTheTextFilters() = runTest {
        val viewModel = viewModel()

        viewModel.pickClub()

        val loaded = assertIs<PlayersListUi.Loaded>(viewModel.uiState.value.list)
        assertEquals(listOf("p1", "p2"), loaded.entries.map { it.id })
        assertEquals(1992, loaded.entries.first().rcPoints)

        viewModel.onAction(PlayersAction.QueryChanged("zoe"))
        assertEquals(listOf("p2"), assertIs<PlayersListUi.Loaded>(viewModel.uiState.value.list).entries.map { it.id })
    }

    @Test
    fun aClubWithoutTeamsShowsTheNoTeamsStateAndFailureStillShowsUnavailable() = runTest {
        data.clubsWithoutTeams += "c1"
        val viewModel = viewModel()

        viewModel.pickClub()

        assertEquals(PlayersListUi.NoTeams, viewModel.uiState.value.list)

        data.unavailable = true
        viewModel.onAction(PlayersAction.RetryClicked)

        assertEquals(PlayersListUi.Unavailable, viewModel.uiState.value.list)
    }

    @Test
    fun changingTheAssociationClearsClubAndSearch() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        viewModel.onAction(PlayersAction.QueryChanged("zoe"))

        viewModel.pick(PlayersAction.AssociationRowClicked, "a2")

        val state = viewModel.uiState.value
        assertEquals("a2", state.association?.id)
        assertNull(state.club)
        assertEquals("", state.query)
        assertEquals(PlayersListUi.PickClub, state.list)
    }

    @Test
    fun changingTheClubClearsTheSearch() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        viewModel.onAction(PlayersAction.QueryChanged("zoe"))

        viewModel.pick(PlayersAction.ClubRowClicked, "c2")

        assertEquals("", viewModel.uiState.value.query)
        assertEquals(listOf("p3"), assertIs<PlayersListUi.Loaded>(viewModel.uiState.value.list).entries.map { it.id })
    }

    @Test
    fun unreachableXttvShowsUnavailableAndRetryRecovers() = runTest {
        val viewModel = viewModel()
        data.unavailable = true

        viewModel.pickClub()
        assertEquals(PlayersListUi.Unavailable, viewModel.uiState.value.list)

        data.unavailable = false
        viewModel.onAction(PlayersAction.RetryClicked)
        assertIs<PlayersListUi.Loaded>(viewModel.uiState.value.list)
    }

    @Test
    fun noConnectionShowsUnavailableAndOneSnackbarAndEvent() = runTest {
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true

        viewModel.pickClub()

        assertEquals(PlayersListUi.Unavailable, viewModel.uiState.value.list)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "players"))), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun aFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        val viewModel = viewModel()
        data.unavailable = true

        viewModel.pickClub()

        assertEquals(PlayersListUi.Unavailable, viewModel.uiState.value.list)
        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun theSnackbarRetryReloadsThePlayers() = runTest {
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true
        viewModel.pickClub()

        data.unavailable = false
        snackbar.messages.single().onAction?.invoke()

        assertIs<PlayersListUi.Loaded>(viewModel.uiState.value.list)
    }

    @Test
    fun aRetryThatFailsAgainWhileTheSnackbarIsUpAddsNoSecondOne() = runTest {
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.RetryClicked)

        assertEquals(1, snackbar.messages.size)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
    }

    @Test
    fun tappingAPlayerRemembersThemAndOpensTheirScreen() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.PlayerClicked("p1"))

        assertEquals(listOf(Player("p1", "Anna Gruber", "c1")), data.remembered)
        assertEquals(PlayersEvent.OpenPlayer("p1"), viewModel.events.first())
    }

    @Test
    fun whenChoosingMyPlayerTappingAPlayerSavesThemAndFinishesInsteadOfOpeningTheirScreen() = runTest {
        val viewModel = viewModel(PlayersMode.ChooseMine)
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.PlayerClicked("p1"))

        assertEquals(listOf(Player("p1", "Anna Gruber", "c1")), data.remembered)
        assertEquals(listOf<UserSelection>(UserSelection.MyPlayer("p1")), data.saved)
        assertEquals(PlayersEvent.Chosen, viewModel.events.first())
    }

    @Test
    fun whenChoosingAFavoriteTappingAPlayerAddsThemAndFinishesWithoutChangingMyPlayer() = runTest {
        val viewModel = viewModel(PlayersMode.ChooseFavorite)
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.PlayerClicked("p1"))

        assertEquals(setOf<Favorite>(Favorite.Player("p1")), data.favorites.value)
        assertTrue(data.saved.isEmpty())
        assertEquals(PlayersEvent.Chosen, viewModel.events.first())
    }

    @Test
    fun whenChoosingAFavoriteTappingAnExistingFavoriteKeepsItAndFinishes() = runTest {
        data.favorites.value = setOf(Favorite.Player("p1"))
        val viewModel = viewModel(PlayersMode.ChooseFavorite)
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.PlayerClicked("p1"))

        assertEquals(setOf<Favorite>(Favorite.Player("p1")), data.favorites.value)
        assertEquals(PlayersEvent.Chosen, viewModel.events.first())
    }

    @Test
    fun browsingNeverChangesMyPlayer() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.PlayerClicked("p1"))

        assertEquals(emptyList(), data.saved)
    }

    @Test
    fun browsingReportsTheScreenAndThePlayerOpened() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.PlayerClicked("p1"))

        assertEquals(
            listOf(
                LoggedEvent("screen_view", mapOf("firebase_screen" to "players", "firebase_screen_class" to "players")),
                LoggedEvent("detail_opened", mapOf("kind" to "player", "from" to "players")),
            ),
            analytics.events,
        )
    }

    @Test
    fun choosingMyPlayerReportsTheChoiceFromHome() = runTest {
        val viewModel = viewModel(PlayersMode.ChooseMine)
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.PlayerClicked("p1"))

        assertEquals(
            listOf(
                LoggedEvent("screen_view", mapOf("firebase_screen" to "choose_player", "firebase_screen_class" to "choose_player")),
                LoggedEvent("my_player_selected", mapOf("source" to "home")),
            ),
            analytics.events,
        )
    }

    @Test
    fun choosingMyPlayerFromSettingsReportsTheChoiceFromSettings() = runTest {
        val viewModel = viewModel(PlayersMode.ChooseMine, AnalyticsSource.SETTINGS)
        viewModel.pickClub()

        viewModel.onAction(PlayersAction.PlayerClicked("p1"))

        assertEquals(LoggedEvent("my_player_selected", mapOf("source" to "settings")), analytics.events.last())
    }

    private fun PlayersViewModel.pull() = onAction(PlayersAction.RefreshRequested)

    private fun PlayersViewModel.names() = assertIs<PlayersListUi.Loaded>(uiState.value.list).entries.map { it.name }

    private fun pulls() = analytics.events.filter { it.name == "pull_to_refresh" }

    @Test
    fun aPullKeepsTheListRaisesThenClearsTheRefreshingFlagAndReportsSuccess() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        val before = viewModel.uiState.value.list
        val gate = CompletableDeferred<Unit>()
        data.forcedTeamsGate = gate

        viewModel.pull()

        assertTrue(viewModel.uiState.value.isRefreshing)
        assertEquals(before, viewModel.uiState.value.list)
        gate.complete(Unit)
        assertFalse(viewModel.uiState.value.isRefreshing)
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "players", "result" to "success"))), pulls())
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPullReplacesTheOldPlayersWithTheFreshOnesAndKeepsTheTypedName() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        viewModel.onAction(PlayersAction.QueryChanged("a"))
        assertEquals(listOf("Anna Gruber"), viewModel.names())

        data.lineupOfC1 = listOf(LineupPlayer("p4", "Berta Aigner"), LineupPlayer("p1", "Anna Gruber", 1992))
        viewModel.pull()

        assertEquals("a", viewModel.uiState.value.query)
        assertEquals(listOf("Anna Gruber", "Berta Aigner"), viewModel.names())
    }

    @Test
    fun aPullReadsTheClubsTeamsAndLineupsFromXttvAgain() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()

        viewModel.pull()

        // The Club's Teams and the lineup of its one Team.
        assertEquals(2, data.forcedReads)
    }

    @Test
    fun aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheList() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        val before = viewModel.uiState.value
        data.unavailable = true
        data.offline = true

        viewModel.pull()

        assertEquals(before, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "players", "result" to "failure"))), pulls())
    }

    @Test
    fun aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheList() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        val before = viewModel.uiState.value
        data.unavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertTrue(analytics.events.none { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "players", "result" to "failure"))), pulls())
    }

    @Test
    fun aFailedPullCanBePulledAgainAtOnce() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        data.unavailable = true
        viewModel.pull()
        assertFalse(viewModel.uiState.value.isRefreshing)

        data.unavailable = false
        data.lineupOfC1 = listOf(LineupPlayer("p4", "Berta Aigner"))
        viewModel.pull()

        assertEquals(listOf("Berta Aigner"), viewModel.names())
    }

    @Test
    fun theOfflineSnackbarOfAPullRetriesThePull() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        data.unavailable = true
        data.offline = true
        viewModel.pull()

        data.unavailable = false
        data.lineupOfC1 = listOf(LineupPlayer("p4", "Berta Aigner"))
        snackbar.messages.single().onAction?.invoke()

        assertEquals(listOf("Berta Aigner"), viewModel.names())
    }

    @Test
    fun aPullWhileNoClubIsChosenDoesNothing() = runTest {
        val viewModel = viewModel()

        viewModel.pull()

        assertEquals(PlayersListUi.PickClub, viewModel.uiState.value.list)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnTheUnavailableStateDoesNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()
        viewModel.pickClub()
        assertEquals(PlayersListUi.Unavailable, viewModel.uiState.value.list)

        viewModel.pull()

        assertEquals(PlayersListUi.Unavailable, viewModel.uiState.value.list)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnAClubWithoutTeamsDoesNothing() = runTest {
        data.clubsWithoutTeams += "c1"
        val viewModel = viewModel()
        viewModel.pickClub()

        viewModel.pull()

        assertEquals(PlayersListUi.NoTeams, viewModel.uiState.value.list)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aSecondPullWhileOneRunsIsIgnored() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        val gate = CompletableDeferred<Unit>()
        data.forcedTeamsGate = gate

        viewModel.pull()
        viewModel.pull()
        gate.complete(Unit)

        assertEquals(2, data.forcedReads)
        assertEquals(1, pulls().size)
    }

    @Test
    fun aPullThatFinishesAfterAnotherClubWasChosenDoesNotReplaceItsList() = runTest {
        val viewModel = viewModel()
        viewModel.pickClub()
        val gate = CompletableDeferred<Unit>()
        data.forcedTeamsGate = gate
        viewModel.pull()

        viewModel.pick(PlayersAction.ClubRowClicked, "c2")
        gate.complete(Unit)

        assertEquals(listOf("Max Mustermann"), viewModel.names())
        assertFalse(viewModel.uiState.value.isRefreshing)
    }
}
