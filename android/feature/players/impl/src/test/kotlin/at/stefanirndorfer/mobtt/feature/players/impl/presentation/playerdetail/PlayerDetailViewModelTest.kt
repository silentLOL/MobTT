package at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.ViewModelStore
import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.ui.section.SectionUi
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import at.stefanirndorfer.mobtt.domain.club.Team
import at.stefanirndorfer.mobtt.domain.club.TeamRepository
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import at.stefanirndorfer.mobtt.domain.player.RankedPlayer
import at.stefanirndorfer.mobtt.domain.rating.GetRatingHistoryUseCase
import at.stefanirndorfer.mobtt.domain.rating.GetRatingsCentralIdUseCase
import at.stefanirndorfer.mobtt.domain.rating.Rating
import at.stefanirndorfer.mobtt.domain.rating.RatingHistory
import at.stefanirndorfer.mobtt.domain.rating.RatingHistoryAvailability
import at.stefanirndorfer.mobtt.domain.rating.RatingHistoryExplanation
import at.stefanirndorfer.mobtt.domain.rating.RatingHistoryRepository
import at.stefanirndorfer.mobtt.domain.rating.RatingUpdate
import at.stefanirndorfer.mobtt.domain.reviewprompt.RatingHistoryVisits
import at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptRequests
import at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptSettings
import at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptState
import at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptStore
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.FavoritesRepository
import at.stefanirndorfer.mobtt.domain.user.GetPlayerClubUseCase
import at.stefanirndorfer.mobtt.domain.user.GetPlayerTeamsUseCase
import at.stefanirndorfer.mobtt.domain.user.GetPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.PlayerClub
import at.stefanirndorfer.mobtt.domain.user.PlayerTeams
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.UserSelection
import at.stefanirndorfer.mobtt.domain.user.UserSelectionRepository
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailAction
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailEvent
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailUiState
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistorySectionUi
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistoryShare
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistorySpan
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * XTTV stand-in: every read throws [DataUnavailable] while [unavailable] is set; [clubUnavailable] and
 * [teamsUnavailable] fail only the Club or the Team list.
 */
private class FakePlayerData :
    PlayerRepository,
    ClubRepository,
    AssociationRepository,
    TeamRepository,
    FavoritesRepository,
    UserSelectionRepository {
    var unavailable = false
    var clubUnavailable = false
    var offline = false
    var teamsUnavailable = false
    var teamListReads = 0

    /** How many Club, Team list, lineup and ranking reads asked for fresh data. */
    var forcedReads = 0

    /** While set, every forced read fails: with [NoConnection] when [offline] is set, otherwise with [DataUnavailable]. */
    var forcedUnavailable = false

    /** While set, a forced Club read waits for it. */
    var forcedClubGate: CompletableDeferred<Unit>? = null
    var clubName = "TTC Olympic"

    private fun forced(forceRefresh: Boolean) {
        if (!forceRefresh) {
            return
        }
        forcedReads++
        if (forcedUnavailable) {
            throw when {
                offline -> NoConnection("No connection")
                else -> DataUnavailable("XTTV unreachable")
            }
        }
    }

    var ratingsCentralId: String? = "163468"
    val rankingReads = mutableListOf<String>()

    /** While not completed, the Club and the Team list never answer. */
    var sectionsGate: CompletableDeferred<Unit>? = null
    var players = listOf(Player("p1", "Anna Gruber", "c1"))
    var teams = listOf(Team("t1", "TTC Olympic 1", "c1", "l1"))
    var lineup = listOf(LineupPlayer("p1", "Anna Gruber"))
    val favorites = MutableStateFlow<Set<Favorite>>(emptySet())

    private fun <T> read(value: T): T {
        if (unavailable) {
            throw DataUnavailable("XTTV unreachable")
        }
        return value
    }

    override suspend fun getPlayer(id: String): Player? = read(players.firstOrNull { it.id == id })

    override suspend fun getLeaguePlayers(leagueId: String): List<Player> = read(players)

    override suspend fun getPlayerRanking(leagueId: String, forceRefresh: Boolean): List<RankedPlayer> {
        rankingReads += leagueId
        return read(players.map { RankedPlayer(it, 1, "t1", 4, 3, 1, ratingsCentralId) })
    }

    override suspend fun getClub(id: String, forceRefresh: Boolean): Club? {
        sectionsGate?.await()
        if (forceRefresh) {
            forcedClubGate?.await()
        }
        forced(forceRefresh)
        if (clubUnavailable) {
            throw when {
                offline -> NoConnection("No connection")
                else -> DataUnavailable("XTTV unreachable")
            }
        }
        return read(Club("c1", clubName, "a1").takeIf { it.id == id })
    }

    override suspend fun searchClubs(query: String): List<Club> = read(emptyList())

    override suspend fun getAssociation(id: String): Association? = read(Association("a1", "WTTV", "WTTV"))

    override suspend fun getAssociations(): List<Association> = read(emptyList())

    override suspend fun getTeam(id: String, forceRefresh: Boolean): Team? = read(teams.firstOrNull { it.id == id })

    override suspend fun getTeams(clubId: String, forceRefresh: Boolean): List<Team> {
        teamListReads++
        sectionsGate?.await()
        forced(forceRefresh)
        if (teamsUnavailable) {
            throw when {
                offline -> NoConnection("No connection")
                else -> DataUnavailable("XTTV unreachable")
            }
        }
        return read(teams.filter { it.clubId == clubId })
    }

    override suspend fun getLineup(teamId: String, forceRefresh: Boolean): List<LineupPlayer> {
        forced(forceRefresh)
        return read(lineup)
    }

    override fun observeFavorites(): Flow<Set<Favorite>> = favorites

    override suspend fun add(favorite: Favorite) = favorites.update { it + favorite }

    override suspend fun remove(favorite: Favorite) = favorites.update { it - favorite }

    override fun observeSelection(): Flow<UserSelection> = flowOf(UserSelection.None)

    override suspend fun saveSelection(selection: UserSelection) = Unit
}

/** Ratings Central stand-in: fails while [unavailable] is set. */
private class FakeRatingHistories : RatingHistoryRepository {
    var unavailable = false
    val reads = mutableListOf<String>()
    var forcedReads = 0
    var forcedUnavailable = false
    var history = RatingHistory(listOf(RatingUpdate(LocalDate(2026, 10, 25), "OÖTTV KW 43", Rating(447, 66), Rating(519, 86), 72)))

    override suspend fun getRatingHistory(ratingsCentralId: String, forceRefresh: Boolean): RatingHistory {
        reads += ratingsCentralId
        if (forceRefresh) {
            forcedReads++
        }
        if (unavailable || (forceRefresh && forcedUnavailable)) {
            throw DataUnavailable("Ratings Central unreachable")
        }
        return history
    }
}

/** The Review prompt's counters, kept in memory. */
private class InMemoryReviewStore(var state: ReviewPromptState = ReviewPromptState()) : ReviewPromptStore {
    override suspend fun read() = state

    override suspend fun update(transform: (ReviewPromptState) -> ReviewPromptState) {
        state = transform(state)
    }
}

/** Established for weeks, with four Rating history views over two days: the next view makes five. */
private val establishedWithFourViews = ReviewPromptState(
    firstLaunch = Instant.parse("2026-10-01T10:00:00Z"),
    launchCount = 5,
    viewCount = 4,
    viewDayCount = 2,
    lastViewDay = LocalDate(2026, 11, 6),
)

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerDetailViewModelTest {
    private val data = FakePlayerData()
    private val analytics = RecordingAnalyticsTracker()
    private val snackbar = SnackbarController()
    private val histories = FakeRatingHistories()
    private var ratingHistoryEnabled = true
    private var ratingHistoryShareEnabled = true
    private var linksHost: String? = null
    private val reviewStore = InMemoryReviewStore()
    private val reviewRequests = ReviewPromptRequests()
    private var reviewsAskedFor = 0

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(playerId: String = "p1", collecting: Boolean = true): PlayerDetailViewModel {
        val fixedClock = object : Clock {
            override fun now() = Instant.parse("2026-11-07T10:00:00Z")
        }
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { reviewRequests.requests.collect { reviewsAskedFor++ } }
        val viewModel = PlayerDetailViewModel(
            playerId = playerId,
            getPlayer = GetPlayerUseCase(data),
            getPlayerClub = GetPlayerClubUseCase(data, data),
            getPlayerTeams = GetPlayerTeamsUseCase(data),
            getRatingsCentralId = GetRatingsCentralIdUseCase(data),
            getRatingHistory = GetRatingHistoryUseCase(
                histories,
                RatingHistoryAvailability(ratingHistoryEnabled, ratingHistoryShareEnabled),
                RatingHistoryExplanation("https://www.ratingscentral.com/HowItWorks.php"),
            ),
            observeFavorites = ObserveFavoritesUseCase(data),
            addFavorite = AddFavoriteUseCase(data, data),
            removeFavorite = RemoveFavoriteUseCase(data),
            ratingHistoryVisits = RatingHistoryVisits(
                store = reviewStore,
                settings = ReviewPromptSettings(enabled = true, appVersion = "1.0"),
                requests = reviewRequests,
                clock = fixedClock,
                timeZone = TimeZone.UTC,
            ),
            appScope = CoroutineScope(backgroundScope.coroutineContext + UnconfinedTestDispatcher(testScheduler)),
            snackbar = snackbar,
            analytics = analytics,
            clock = fixedClock,
            links = FixtureLinks(linksHost, sharingEnabled = true),
        )
        if (collecting) {
            backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        }
        return viewModel
    }

    @Test
    fun aResolvablePlayerShowsNameClubAssociationAndTeams() = runTest {
        val state = assertIs<PlayerDetailUiState.Content>(viewModel().uiState.value)

        assertEquals(Player("p1", "Anna Gruber", "c1"), state.player)
        assertEquals(SectionUi.Loaded(PlayerClub("TTC Olympic", "WTTV")), state.club)
        assertEquals(SectionUi.Loaded(PlayerTeams(data.teams)), state.teams)
        assertFalse(state.isFavorite)
    }

    @Test
    fun theScreenShowsThePlayerBeforeItsSectionsLoad() = runTest {
        data.sectionsGate = CompletableDeferred()

        val state = assertIs<PlayerDetailUiState.Content>(viewModel().uiState.value)

        assertEquals("Anna Gruber", state.player.name)
        assertEquals(SectionUi.Loading, state.club)
        assertEquals(SectionUi.Loading, state.teams)
    }

    @Test
    fun anUnresolvablePlayerShowsUnavailable() = runTest {
        assertEquals(PlayerDetailUiState.Unavailable, viewModel("gone").uiState.value)
    }

    @Test
    fun unreachableDataShowsUnavailableInsteadOfCrashing() = runTest {
        data.unavailable = true

        assertEquals(PlayerDetailUiState.Unavailable, viewModel().uiState.value)
    }

    @Test
    fun anUnreachableClubLeavesTheTeamsLoaded() = runTest {
        data.clubUnavailable = true

        val state = assertIs<PlayerDetailUiState.Content>(viewModel().uiState.value)

        assertEquals(SectionUi.Unavailable, state.club)
        assertEquals(SectionUi.Loaded(PlayerTeams(data.teams)), state.teams)
    }

    @Test
    fun unreachableTeamsLeaveTheClubLoaded() = runTest {
        data.teamsUnavailable = true

        val state = assertIs<PlayerDetailUiState.Content>(viewModel().uiState.value)

        assertEquals(SectionUi.Loaded(PlayerClub("TTC Olympic", "WTTV")), state.club)
        assertEquals(SectionUi.Unavailable, state.teams)
    }

    @Test
    fun noConnectionOnSeveralSectionsShowsOneSnackbarAndOneEvent() = runTest {
        data.clubUnavailable = true
        data.teamsUnavailable = true
        data.offline = true

        val state = assertIs<PlayerDetailUiState.Content>(viewModel().uiState.value)

        assertEquals(SectionUi.Unavailable, state.club)
        assertEquals(SectionUi.Unavailable, state.teams)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(LoggedEvent("no_connection_shown", mapOf("screen" to "player_detail")), analytics.events.last { it.name == "no_connection_shown" })
    }

    @Test
    fun aSectionFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        data.clubUnavailable = true

        viewModel()

        assertEquals(emptyList(), snackbar.messages)
        assertEquals(0, analytics.events.count { it.name == "no_connection_shown" })
    }

    @Test
    fun theSnackbarRetryReloadsTheUnavailableSectionsOnly() = runTest {
        data.clubUnavailable = true
        data.offline = true
        val viewModel = viewModel()
        val teamReadsBefore = data.teamListReads

        data.clubUnavailable = false
        snackbar.messages.single().onAction?.invoke()

        val state = assertIs<PlayerDetailUiState.Content>(viewModel.uiState.value)
        assertEquals(SectionUi.Loaded(PlayerClub("TTC Olympic", "WTTV")), state.club)
        assertEquals(teamReadsBefore, data.teamListReads)
    }

    @Test
    fun retryingTheClubReloadsOnlyTheClub() = runTest {
        data.clubUnavailable = true
        val viewModel = viewModel()
        val teamReadsBefore = data.teamListReads

        data.clubUnavailable = false
        viewModel.onAction(PlayerDetailAction.ClubRetryClicked)

        val state = assertIs<PlayerDetailUiState.Content>(viewModel.uiState.value)
        assertEquals(SectionUi.Loaded(PlayerClub("TTC Olympic", "WTTV")), state.club)
        assertEquals(teamReadsBefore, data.teamListReads)
    }

    @Test
    fun retryingTheTeamsReloadsThem() = runTest {
        data.teamsUnavailable = true
        val viewModel = viewModel()

        data.teamsUnavailable = false
        viewModel.onAction(PlayerDetailAction.TeamsRetryClicked)

        assertEquals(SectionUi.Loaded(PlayerTeams(data.teams)), assertIs<PlayerDetailUiState.Content>(viewModel.uiState.value).teams)
    }

    @Test
    fun tappingTheStarAddsThePlayerAsFavoriteAndTappingAgainRemovesIt() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.FavoriteClicked)
        assertEquals(setOf<Favorite>(Favorite.Player("p1")), data.favorites.value)
        assertTrue(assertIs<PlayerDetailUiState.Content>(viewModel.uiState.value).isFavorite)

        viewModel.onAction(PlayerDetailAction.FavoriteClicked)
        assertEquals(emptySet(), data.favorites.value)
        assertFalse(assertIs<PlayerDetailUiState.Content>(viewModel.uiState.value).isFavorite)
    }

    @Test
    fun aPlayerAlreadyFavoriteShowsAsFavoriteAndOtherFavoritesStayUntouched() = runTest {
        data.favorites.value = setOf(Favorite.Player("p1"), Favorite.Club("c1"))
        val viewModel = viewModel()
        assertTrue(assertIs<PlayerDetailUiState.Content>(viewModel.uiState.value).isFavorite)

        viewModel.onAction(PlayerDetailAction.FavoriteClicked)

        assertEquals(setOf<Favorite>(Favorite.Club("c1")), data.favorites.value)
    }

    @Test
    fun tappingTheStarWithoutContentChangesNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.FavoriteClicked)

        assertEquals(emptySet(), data.favorites.value)
    }

    @Test
    fun tappingTheClubOrATeamEmitsTheMatchingEvent() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.ClubClicked)
        assertEquals(PlayerDetailEvent.OpenClub("c1"), viewModel.events.first())

        viewModel.onAction(PlayerDetailAction.TeamClicked("t1"))
        assertEquals(PlayerDetailEvent.OpenTeam("t1"), viewModel.events.first())
    }

    @Test
    fun opensTheScreenAndReportsTheScreenView() = runTest {
        viewModel()

        assertEquals(listOf(LoggedEvent("screen_view", mapOf("firebase_screen" to "player_detail", "firebase_screen_class" to "player_detail"))), analytics.events)
    }

    @Test
    fun togglingTheStarReportsTheFavoriteWithoutAName() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.FavoriteClicked)
        viewModel.onAction(PlayerDetailAction.FavoriteClicked)

        assertEquals(
            listOf(
                LoggedEvent("favorite_toggled", mapOf("kind" to "player", "enabled" to "true")),
                LoggedEvent("favorite_toggled", mapOf("kind" to "player", "enabled" to "false")),
            ),
            analytics.events.drop(1),
        )
    }

    @Test
    fun openingTheClubOrATeamReportsWhereFromAndNothingElse() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.ClubClicked)
        viewModel.onAction(PlayerDetailAction.TeamClicked("t1"))

        assertEquals(
            listOf(
                LoggedEvent("detail_opened", mapOf("kind" to "club", "from" to "player_detail")),
                LoggedEvent("detail_opened", mapOf("kind" to "team", "from" to "player_detail")),
            ),
            analytics.events.drop(1),
        )
    }

    @Test
    fun aFavoriteTapWithoutContentReportsNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.FavoriteClicked)

        assertEquals(1, analytics.events.size)
    }

    private fun PlayerDetailViewModel.content() = assertIs<PlayerDetailUiState.Content>(uiState.value)

    @Test
    fun aPlayerWithARatingsCentralEntryShowsTheRatingHistoryLoaded() = runTest {
        val viewModel = viewModel()

        assertEquals(
            RatingHistorySectionUi(history = SectionUi.Loaded(histories.history), since = LocalDate(2025, 11, 7), shareEnabled = true),
            viewModel.content().ratingHistory,
        )
        assertEquals(listOf("163468"), histories.reads)
    }

    @Test
    fun theRatingsCentralEntryIsLookedUpInTheLeagueOfThePlayersTeam() = runTest {
        viewModel()

        assertEquals(listOf("l1"), data.rankingReads)
    }

    @Test
    fun anUnreachableRatingHistoryIsUnavailableAndRetryReloadsIt() = runTest {
        histories.unavailable = true
        val viewModel = viewModel()
        assertEquals(SectionUi.Unavailable, viewModel.content().ratingHistory?.history)

        histories.unavailable = false
        viewModel.onAction(PlayerDetailAction.RatingHistoryRetryClicked)

        assertEquals(SectionUi.Loaded(histories.history), viewModel.content().ratingHistory?.history)
    }

    @Test
    fun aPlayerWithoutARatingsCentralEntryHasNoRatingHistory() = runTest {
        data.ratingsCentralId = null

        assertNull(viewModel().content().ratingHistory)
    }

    @Test
    fun aPlayerWithoutTeamsHasNoRatingHistory() = runTest {
        data.teams = emptyList()

        assertNull(viewModel().content().ratingHistory)
        assertEquals(emptyList(), data.rankingReads)
    }

    @Test
    fun theRatingHistoryWaitsForTheTeams() = runTest {
        data.sectionsGate = CompletableDeferred()

        assertNull(viewModel().content().ratingHistory)
        assertEquals(emptyList(), data.rankingReads)
    }

    @Test
    fun withRatingHistoriesSwitchedOffNothingIsShownOrAsked() = runTest {
        ratingHistoryEnabled = false

        assertNull(viewModel().content().ratingHistory)
        assertEquals(emptyList(), data.rankingReads)
    }

    private fun update(date: LocalDate, points: Int) = RatingUpdate(date, "Week", Rating(points - 10, 70), Rating(points, 70), 10)

    private fun PlayerDetailViewModel.openedRatingHistory(): RatingHistorySectionUi = assertIs<PlayerDetailUiState.Content>(uiState.value).ratingHistory!!

    @Test
    fun theRatingHistoryStartsOnTheLast12Months() = runTest {
        val old = update(LocalDate(2025, 10, 19), 331)
        val recent = update(LocalDate(2026, 10, 25), 519)
        histories.history = RatingHistory(listOf(old, recent))

        val section = viewModel().openedRatingHistory()

        assertEquals(RatingHistorySpan.LAST_YEAR, section.span)
        assertEquals(listOf(recent), section.visibleUpdates)
    }

    @Test
    fun choosingAllShowsTheWholeRatingHistory() = runTest {
        val old = update(LocalDate(2025, 10, 19), 331)
        val recent = update(LocalDate(2026, 10, 25), 519)
        histories.history = RatingHistory(listOf(old, recent))
        val viewModel = viewModel()
        viewModel.openedRatingHistory()

        viewModel.onAction(PlayerDetailAction.RatingHistorySpanChosen(RatingHistorySpan.ALL))

        assertEquals(listOf(old, recent), viewModel.content().ratingHistory?.visibleUpdates)
    }

    @Test
    fun aRatingUpdateExactly12MonthsAgoStillCounts() = runTest {
        val edge = update(LocalDate(2025, 11, 7), 400)
        histories.history = RatingHistory(listOf(edge))

        assertEquals(listOf(edge), viewModel().openedRatingHistory().visibleUpdates)
    }

    @Test
    fun aPlayerWithoutARecentRatingUpdateIsToldSoInTheLast12Months() = runTest {
        histories.history = RatingHistory(listOf(update(LocalDate(2024, 3, 1), 331)))

        val section = viewModel().openedRatingHistory()

        assertTrue(section.hasNoRecentUpdate)
        assertEquals(emptyList(), section.visibleUpdates)
    }

    @Test
    fun anEmptyRatingHistoryIsNotMistakenForAnOldOne() = runTest {
        histories.history = RatingHistory(emptyList())

        assertFalse(viewModel().openedRatingHistory().hasNoRecentUpdate)
    }

    @Test
    fun dotsAreDrawnUpTo40RatingUpdatesInTheVisibleSpan() = runTest {
        val start = LocalDate(2025, 9, 14)
        histories.history = RatingHistory(List(60) { update(LocalDate.fromEpochDays(start.toEpochDays() + it * 7L), 500 + it) })
        val viewModel = viewModel()

        val lastYear = viewModel.openedRatingHistory()
        assertEquals(52, lastYear.visibleUpdates.size)
        assertFalse(lastYear.showsDots)

        histories.history = RatingHistory(histories.history.updates.takeLast(40))
        val fewer = viewModel()
        assertTrue(fewer.openedRatingHistory().showsDots)
    }

    @Test
    fun aLoadedRatingHistoryCanBeShared() = runTest {
        assertTrue(viewModel().openedRatingHistory().canShare)
    }

    @Test
    fun withSharingSwitchedOffTheRatingHistoryCannotBeShared() = runTest {
        ratingHistoryShareEnabled = false

        assertFalse(viewModel().openedRatingHistory().canShare)
    }

    @Test
    fun anUnavailableRatingHistoryCannotBeShared() = runTest {
        histories.unavailable = true

        assertFalse(viewModel().openedRatingHistory().canShare)
    }

    @Test
    fun anEmptyRatingHistoryCannotBeShared() = runTest {
        histories.history = RatingHistory(emptyList())

        assertFalse(viewModel().openedRatingHistory().canShare)
    }

    @Test
    fun aRatingHistoryWithoutAnUpdateInTheChosenSpanCannotBeShared() = runTest {
        histories.history = RatingHistory(listOf(update(LocalDate(2024, 3, 2), 331)))

        assertFalse(viewModel().openedRatingHistory().canShare)
    }

    @Test
    fun sharingTheRatingHistoryReportsItAndSendsTheChartOnScreen() = runTest {
        val old = update(LocalDate(2025, 10, 19), 331)
        val recent = update(LocalDate(2026, 10, 25), 519)
        histories.history = RatingHistory(listOf(old, recent))
        val viewModel = viewModel()
        viewModel.openedRatingHistory()

        viewModel.onAction(PlayerDetailAction.RatingHistoryShareClicked)

        assertEquals(
            PlayerDetailEvent.ShareRatingHistory(RatingHistoryShare(playerName = "Anna Gruber", current = Rating(519, 70), updates = listOf(recent)), link = null),
            viewModel.events.first(),
        )
        assertEquals(listOf(LoggedEvent("rating_history_share_tapped", emptyMap())), analytics.events.drop(1))
    }

    @Test
    fun theSharedChartCarriesThePlayerLinkWhenThereIsALinksDomain() = runTest {
        linksHost = "links.mobtt.example"
        histories.history = RatingHistory(listOf(update(LocalDate(2026, 10, 25), 519)))
        val viewModel = viewModel()
        viewModel.openedRatingHistory()

        viewModel.onAction(PlayerDetailAction.RatingHistoryShareClicked)

        assertEquals("https://links.mobtt.example/p/p1", assertIs<PlayerDetailEvent.ShareRatingHistory>(viewModel.events.first()).link)
    }

    @Test
    fun theSharedChartFollowsTheChosenSpan() = runTest {
        val old = update(LocalDate(2025, 10, 19), 331)
        val recent = update(LocalDate(2026, 10, 25), 519)
        histories.history = RatingHistory(listOf(old, recent))
        val viewModel = viewModel()
        viewModel.openedRatingHistory()
        viewModel.onAction(PlayerDetailAction.RatingHistorySpanChosen(RatingHistorySpan.ALL))

        viewModel.onAction(PlayerDetailAction.RatingHistoryShareClicked)

        assertEquals(listOf(old, recent), (viewModel.events.first() as PlayerDetailEvent.ShareRatingHistory).share.updates)
    }

    @Test
    fun theInfoButtonOpensTheExplanationAndReportsIt() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.RatingInfoClicked)

        assertTrue(viewModel.content().ratingInfoShown)
        assertEquals(listOf(LoggedEvent("rating_info_opened", emptyMap())), analytics.events.drop(1))
    }

    @Test
    fun dismissingTheExplanationClosesIt() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(PlayerDetailAction.RatingInfoClicked)

        viewModel.onAction(PlayerDetailAction.RatingInfoDismissed)

        assertFalse(viewModel.content().ratingInfoShown)
    }

    @Test
    fun theExplanationsLinkOpensRatingsCentralsHowItWorksPage() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.RatingInfoLinkClicked)

        assertEquals(PlayerDetailEvent.OpenWebPage("https://www.ratingscentral.com/HowItWorks.php"), viewModel.events.first())
    }

    /** The user leaves Player detail: the screen is popped and its ViewModel cleared. */
    private fun PlayerDetailViewModel.leave() {
        val store = ViewModelStore()
        val viewModel = this
        ViewModelProvider(
            store,
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T = viewModel as T
            },
        )[PlayerDetailViewModel::class.java]
        store.clear()
    }

    private val reviewPromptEvent = LoggedEvent("review_prompt_requested", emptyMap())

    @Test
    fun leavingAfterTheFifthRatingHistoryViewAsksForAReviewAndLogsIt() = runTest {
        reviewStore.state = establishedWithFourViews
        val viewModel = viewModel()
        assertEquals(0, reviewsAskedFor)

        viewModel.leave()

        assertEquals(1, reviewsAskedFor)
        assertEquals(listOf(reviewPromptEvent), analytics.events.filter { it.name == "review_prompt_requested" })
    }

    @Test
    fun leavingBeforeEnoughViewsDoesNotAsk() = runTest {
        val viewModel = viewModel()

        viewModel.leave()

        assertEquals(0, reviewsAskedFor)
        assertEquals(1, reviewStore.state.viewCount)
        assertTrue(analytics.events.none { it.name == "review_prompt_requested" })
    }

    @Test
    fun aRatingHistoryThatCouldNotBeLoadedNeverAsks() = runTest {
        reviewStore.state = establishedWithFourViews
        histories.unavailable = true
        val viewModel = viewModel()

        viewModel.leave()

        assertEquals(0, reviewsAskedFor)
        assertEquals(4, reviewStore.state.viewCount)
    }

    @Test
    fun aRatingHistoryThatFailsToReloadAfterBeingViewedNeverAsks() = runTest {
        reviewStore.state = establishedWithFourViews
        val viewModel = viewModel()
        assertEquals(5, reviewStore.state.viewCount)

        histories.unavailable = true
        viewModel.onAction(PlayerDetailAction.RatingHistoryRetryClicked)
        viewModel.leave()

        assertEquals(0, reviewsAskedFor)
    }

    @Test
    fun aRatingHistoryWithoutAnyRatingUpdateCountsNoView() = runTest {
        reviewStore.state = establishedWithFourViews
        histories.history = RatingHistory(emptyList())
        val viewModel = viewModel()

        viewModel.leave()

        assertEquals(0, reviewsAskedFor)
        assertEquals(4, reviewStore.state.viewCount)
    }

    @Test
    fun aPlayerWithoutARatingHistoryCountsNoView() = runTest {
        reviewStore.state = establishedWithFourViews
        data.ratingsCentralId = null
        val viewModel = viewModel()

        viewModel.leave()

        assertEquals(0, reviewsAskedFor)
        assertEquals(4, reviewStore.state.viewCount)
    }

    @Test
    fun reloadingTheRatingHistoryCountsOneViewPerVisit() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(PlayerDetailAction.RatingHistorySpanChosen(RatingHistorySpan.ALL))
        viewModel.onAction(PlayerDetailAction.RatingHistoryRetryClicked)
        viewModel.onAction(PlayerDetailAction.FavoriteClicked)

        assertEquals(1, reviewStore.state.viewCount)
    }

    @Test
    fun aPlayerThatCannotBeFoundNeverAsks() = runTest {
        reviewStore.state = establishedWithFourViews
        val viewModel = viewModel("gone")

        viewModel.leave()

        assertEquals(0, reviewsAskedFor)
    }

    private fun PlayerDetailViewModel.pull() = onAction(PlayerDetailAction.RefreshRequested)

    private fun pulls() = analytics.events.filter { it.name == "pull_to_refresh" }

    private fun pullEvent(result: String) = LoggedEvent("pull_to_refresh", mapOf("screen" to "player_detail", "result" to result))

    @Test
    fun aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() = runTest {
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel()
        val before = viewModel.content()
        data.forcedClubGate = gate

        viewModel.pull()

        assertTrue(viewModel.content().isRefreshing)
        assertEquals(before.copy(isRefreshing = true), viewModel.content())
        gate.complete(Unit)
        assertFalse(viewModel.content().isRefreshing)
        assertEquals(listOf(pullEvent("success")), pulls())
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPullReplacesTheClubTheTeamsAndTheRatingHistoryWithFreshData() = runTest {
        val viewModel = viewModel()
        val fresh = RatingHistory(listOf(update(LocalDate(2026, 11, 1), 600)))

        data.clubName = "TTC Neu"
        data.teams = listOf(Team("t1", "TTC Olympic 1", "c1", "l1"), Team("t2", "TTC Olympic 2", "c1", "l2"))
        histories.history = fresh
        viewModel.pull()

        assertEquals(SectionUi.Loaded(PlayerClub("TTC Neu", "WTTV")), viewModel.content().club)
        assertEquals(SectionUi.Loaded(PlayerTeams(data.teams)), viewModel.content().teams)
        assertEquals(SectionUi.Loaded(fresh), viewModel.content().ratingHistory?.history)
        assertEquals(1, histories.forcedReads)
        assertEquals(listOf("163468"), histories.reads.takeLast(1))
    }

    @Test
    fun aFreshRatingHistoryKeepsTheChosenSpan() = runTest {
        val viewModel = viewModel()
        viewModel.onAction(PlayerDetailAction.RatingHistorySpanChosen(RatingHistorySpan.ALL))

        viewModel.pull()

        assertEquals(RatingHistorySpan.ALL, viewModel.content().ratingHistory?.span)
    }

    @Test
    fun aPullOnlyRefreshesTheSectionsThatHaveLoaded() = runTest {
        data.clubUnavailable = true
        val viewModel = viewModel()
        assertEquals(SectionUi.Unavailable, viewModel.content().club)
        val clubReads = data.forcedReads

        data.clubUnavailable = false
        data.clubName = "TTC Neu"
        viewModel.pull()

        assertEquals(SectionUi.Unavailable, viewModel.content().club)
        assertTrue(viewModel.content().teams is SectionUi.Loaded)
        assertEquals(clubReads + 2, data.forcedReads)
    }

    @Test
    fun aSectionStillLoadingStaysLoadingDuringAPull() = runTest {
        data.sectionsGate = CompletableDeferred()
        val viewModel = viewModel()

        viewModel.pull()

        assertEquals(SectionUi.Loading, viewModel.content().club)
        assertEquals(SectionUi.Loading, viewModel.content().teams)
        assertEquals(0, data.forcedReads)
        assertEquals(0, histories.forcedReads)
        assertEquals(listOf(pullEvent("success")), pulls())
    }

    @Test
    fun aPlayerWithoutARatingHistoryAsksRatingsCentralForNothing() = runTest {
        data.ratingsCentralId = null
        val viewModel = viewModel()

        viewModel.pull()

        assertEquals(0, histories.forcedReads)
        assertNull(viewModel.content().ratingHistory)
    }

    @Test
    fun aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() = runTest {
        val viewModel = viewModel()
        val before = viewModel.content()
        data.forcedUnavailable = true
        data.offline = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(listOf(pullEvent("failure")), pulls())
    }

    @Test
    fun aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() = runTest {
        val viewModel = viewModel()
        val before = viewModel.content()
        data.forcedUnavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertTrue(analytics.events.none { it.name == "no_connection_shown" })
        assertEquals(listOf(pullEvent("failure")), pulls())
    }

    @Test
    fun aRatingHistoryThatFailsToRefreshFailsThePullAndKeepsEverythingAsItWas() = runTest {
        val viewModel = viewModel()
        val before = viewModel.content()
        data.clubName = "TTC Neu"
        histories.forcedUnavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertEquals(listOf(pullEvent("failure")), pulls())
    }

    @Test
    fun aFailedPullCanBePulledAgainAtOnce() = runTest {
        val viewModel = viewModel()
        data.forcedUnavailable = true
        viewModel.pull()
        assertFalse(viewModel.content().isRefreshing)

        data.forcedUnavailable = false
        data.clubName = "TTC Neu"
        viewModel.pull()

        assertEquals(SectionUi.Loaded(PlayerClub("TTC Neu", "WTTV")), viewModel.content().club)
    }

    @Test
    fun theOfflineSnackbarOfAPullRetriesThePull() = runTest {
        val viewModel = viewModel()
        data.forcedUnavailable = true
        data.offline = true
        viewModel.pull()

        data.forcedUnavailable = false
        data.clubName = "TTC Neu"
        snackbar.messages.single().onAction?.invoke()

        assertEquals(SectionUi.Loaded(PlayerClub("TTC Neu", "WTTV")), viewModel.content().club)
    }

    @Test
    fun aPullOnTheUnavailableScreenDoesNothing() = runTest {
        val viewModel = viewModel("gone")

        viewModel.pull()

        assertEquals(PlayerDetailUiState.Unavailable, viewModel.uiState.value)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullWhileLoadingDoesNothing() = runTest {
        val viewModel = viewModel(collecting = false)
        assertEquals(PlayerDetailUiState.Loading, viewModel.uiState.value)

        viewModel.pull()

        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
        assertEquals(PlayerDetailUiState.Loading, viewModel.uiState.value)
    }

    @Test
    fun aSecondPullWhileOneRunsIsIgnored() = runTest {
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel()
        data.forcedClubGate = gate

        viewModel.pull()
        viewModel.pull()
        gate.complete(Unit)

        assertEquals(1, histories.forcedReads)
        assertEquals(1, pulls().size)
    }
}
