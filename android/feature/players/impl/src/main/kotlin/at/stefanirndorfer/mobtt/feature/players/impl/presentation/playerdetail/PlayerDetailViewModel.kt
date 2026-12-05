package at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsKind
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsScreen
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.NoOpAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.detailOpened
import at.stefanirndorfer.mobtt.core.analytics.favoriteToggled
import at.stefanirndorfer.mobtt.core.analytics.noConnectionShown
import at.stefanirndorfer.mobtt.core.analytics.ratingHistoryShareTapped
import at.stefanirndorfer.mobtt.core.analytics.ratingInfoOpened
import at.stefanirndorfer.mobtt.core.analytics.reviewPromptRequested
import at.stefanirndorfer.mobtt.core.analytics.screenView
import at.stefanirndorfer.mobtt.core.ui.RetryTrigger
import at.stefanirndorfer.mobtt.core.ui.refresh.PullToRefreshRunner
import at.stefanirndorfer.mobtt.core.ui.section.SectionUi
import at.stefanirndorfer.mobtt.core.ui.section.section
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.rating.GetRatingHistoryUseCase
import at.stefanirndorfer.mobtt.domain.rating.GetRatingsCentralIdUseCase
import at.stefanirndorfer.mobtt.domain.rating.RatingHistory
import at.stefanirndorfer.mobtt.domain.reviewprompt.RatingHistoryVisits
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.GetPlayerClubUseCase
import at.stefanirndorfer.mobtt.domain.user.GetPlayerTeamsUseCase
import at.stefanirndorfer.mobtt.domain.user.GetPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.PlayerClub
import at.stefanirndorfer.mobtt.domain.user.PlayerTeams
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailAction
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailEvent
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailUiState
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistorySectionUi
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistoryShare
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistorySpan
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.mapLatest
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.shareIn
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.DatePeriod
import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.minus
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class PlayerDetailViewModel(
    private val playerId: String,
    private val getPlayer: GetPlayerUseCase,
    private val getPlayerClub: GetPlayerClubUseCase,
    private val getPlayerTeams: GetPlayerTeamsUseCase,
    private val getRatingsCentralId: GetRatingsCentralIdUseCase,
    private val getRatingHistory: GetRatingHistoryUseCase,
    private val observeFavorites: ObserveFavoritesUseCase,
    private val addFavorite: AddFavoriteUseCase,
    private val removeFavorite: RemoveFavoriteUseCase,
    ratingHistoryVisits: RatingHistoryVisits,
    private val appScope: CoroutineScope,
    private val snackbar: SnackbarController,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
    private val clock: Clock = Clock.System,
    private val links: FixtureLinks = FixtureLinks(host = null, sharingEnabled = false),
) : ViewModel() {
    init {
        analytics.screenView(AnalyticsScreen.PLAYER_DETAIL)
    }

    /** Counts the Rating history views of this visit for the Review prompt (ADR-0013). */
    private val visit = ratingHistoryVisits.start()

    /** The view is counted off the main thread; leaving waits for it, so a quick exit cannot overtake it. */
    private var viewCounting: Job? = null

    private val clubRetry = RetryTrigger()

    private val teamsRetry = RetryTrigger()

    private val ratingHistoryRetry = RetryTrigger()

    private val ratingHistorySpan = MutableStateFlow(RatingHistorySpan.LAST_YEAR)

    private val ratingInfoShown = MutableStateFlow(false)

    /** The Ratings Central entry the shown Rating history was read for, so a Refresh can ask for it again. */
    @Volatile
    private var ratingsCentralId: String? = null

    private val refresher = PullToRefreshRunner(
        scope = viewModelScope,
        screen = AnalyticsScreen.PLAYER_DETAIL,
        analytics = analytics,
        snackbar = snackbar,
        onRetry = { onAction(PlayerDetailAction.RefreshRequested) },
    )

    /** What the last successful Refresh read; it replaces what the sections loaded. */
    private val refreshed = MutableStateFlow(RefreshedData())

    private val refresh = combine(refreshed, refresher.isRefreshing, ::RefreshView)

    @OptIn(ExperimentalCoroutinesApi::class)
    val uiState: StateFlow<PlayerDetailUiState> = flow { emit(loadPlayer()) }
        .flatMapLatest { player ->
            if (player == null) {
                flowOf(PlayerDetailUiState.Unavailable)
            } else {
                val teams = teamsRetry.section(onNoConnection = ::reportNoConnection) { getPlayerTeams(player) }
                    .shareIn(viewModelScope, SharingStarted.WhileSubscribed(), replay = 1)
                combine(
                    observeFavorites(),
                    clubRetry.section(onNoConnection = ::reportNoConnection) { getPlayerClub(player) },
                    teams,
                    ratingHistorySection(player, teams),
                    ratingInfoShown,
                ) { favorites, club, teamsSection, ratingHistory, infoShown ->
                    PlayerDetailUiState.Content(player, Favorite.Player(playerId) in favorites, club, teamsSection, ratingHistory, infoShown)
                }
            }
        }
        .combine(refresh) { state, refresh ->
            if (state is PlayerDetailUiState.Content) {
                state.copy(
                    club = refresh.data.club ?: state.club,
                    teams = refresh.data.teams ?: state.teams,
                    ratingHistory = state.ratingHistory?.let { section -> section.copy(history = refresh.data.ratingHistory ?: section.history) },
                    isRefreshing = refresh.isRefreshing,
                )
            } else {
                state
            }
        }
        .onEach(::trackVisit)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), PlayerDetailUiState.Loading)

    private val eventChannel = Channel<PlayerDetailEvent>()
    val events: Flow<PlayerDetailEvent> = eventChannel.receiveAsFlow()

    fun onAction(action: PlayerDetailAction) {
        when (action) {
            PlayerDetailAction.RefreshRequested -> refresh()
            PlayerDetailAction.FavoriteClicked -> toggleFavorite()
            PlayerDetailAction.ClubClicked -> openClub()
            is PlayerDetailAction.TeamClicked -> openTeam(action.teamId)
            PlayerDetailAction.ClubRetryClicked -> clubRetry.retry()
            PlayerDetailAction.TeamsRetryClicked -> teamsRetry.retry()
            PlayerDetailAction.RatingHistoryRetryClicked -> ratingHistoryRetry.retry()
            is PlayerDetailAction.RatingHistorySpanChosen -> ratingHistorySpan.value = action.span
            PlayerDetailAction.RatingHistoryShareClicked -> shareRatingHistory()
            PlayerDetailAction.RatingInfoClicked -> {
                ratingInfoShown.value = true
                analytics.ratingInfoOpened()
            }
            PlayerDetailAction.RatingInfoDismissed -> ratingInfoShown.value = false
            PlayerDetailAction.RatingInfoLinkClicked -> viewModelScope.launch { eventChannel.send(PlayerDetailEvent.OpenWebPage(getRatingHistory.explanationUrl)) }
        }
    }

    /**
     * Reads the Club, the Teams and the Rating history again, bypassing the cache, for the sections that have loaded.
     * Sections still loading or unavailable are left alone, and a failed read keeps everything as it was. The Player
     * comes from the picked Players on this device, so it is not read again. Loading and the unavailable state ignore a
     * pull.
     */
    private fun refresh() {
        val content = uiState.value as? PlayerDetailUiState.Content ?: return
        val player = content.player
        refresher.launch {
            val data = coroutineScope {
                val club = content.club.takeIf { it is SectionUi.Loaded }?.let { async { getPlayerClub(player, forceRefresh = true) } }
                val teams = content.teams.takeIf { it is SectionUi.Loaded }?.let { async { getPlayerTeams(player, forceRefresh = true) } }
                val history = ratingsCentralId?.takeIf { content.ratingHistory?.history is SectionUi.Loaded }
                    ?.let { id -> async { getRatingHistory(id, forceRefresh = true) } }
                RefreshedData(
                    club = club?.let { SectionUi.Loaded(it.await()) },
                    teams = teams?.let { SectionUi.Loaded(it.await()) },
                    ratingHistory = history?.let { SectionUi.Loaded(it.await()) },
                )
            }
            refreshed.update { RefreshedData(data.club ?: it.club, data.teams ?: it.teams, data.ratingHistory ?: it.ratingHistory) }
        }
    }

    /**
     * Sections that fail together produce one snackbar (the controller drops a repeat). Its Retry reloads the sections
     * that are unavailable now, not the ones that loaded.
     */
    private fun reportNoConnection() {
        if (snackbar.show(SnackbarMessage.noConnection(onRetry = ::retryUnavailableSections))) {
            analytics.noConnectionShown(AnalyticsScreen.PLAYER_DETAIL)
        }
    }

    private fun retryUnavailableSections() {
        val content = uiState.value as? PlayerDetailUiState.Content ?: return
        if (content.club == SectionUi.Unavailable) {
            clubRetry.retry()
        }
        if (content.teams == SectionUi.Unavailable) {
            teamsRetry.retry()
        }
        if (content.ratingHistory?.history == SectionUi.Unavailable) {
            ratingHistoryRetry.retry()
        }
    }

    private fun trackVisit(state: PlayerDetailUiState) {
        when (state) {
            PlayerDetailUiState.Loading, PlayerDetailUiState.Unavailable -> Unit
            is PlayerDetailUiState.Content -> when (val history = state.ratingHistory?.history) {
                // A history without a single Rating update shows an empty chart: nothing the user can have found useful.
                is SectionUi.Loaded -> if (history.value.updates.isNotEmpty() && viewCounting == null) {
                    viewCounting = appScope.launch { visit.onRatingHistoryLoaded() }
                }
                SectionUi.Unavailable -> visit.onUnavailable()
                SectionUi.Loading, null -> Unit
            }
        }
    }

    /** The screen was popped. [viewModelScope] is already cancelled, so the app's scope finishes the visit. */
    override fun onCleared() {
        appScope.launch {
            viewCounting?.join()
            if (visit.onLeave()) {
                analytics.reviewPromptRequested()
            }
        }
    }

    private fun shareRatingHistory() {
        val content = uiState.value as? PlayerDetailUiState.Content ?: return
        val section = content.ratingHistory?.takeIf { it.canShare } ?: return
        val updates = section.visibleUpdates
        analytics.ratingHistoryShareTapped()
        val share = RatingHistoryShare(playerName = content.player.name, current = updates.last().after, updates = updates)
        viewModelScope.launch { eventChannel.send(PlayerDetailEvent.ShareRatingHistory(share, links.playerLinkTo(playerId))) }
    }

    private fun openClub() {
        val content = uiState.value as? PlayerDetailUiState.Content ?: return
        val clubId = content.player.clubId
        analytics.detailOpened(AnalyticsKind.CLUB, from = AnalyticsScreen.PLAYER_DETAIL)
        viewModelScope.launch { eventChannel.send(PlayerDetailEvent.OpenClub(clubId)) }
    }

    private fun openTeam(teamId: String) {
        analytics.detailOpened(AnalyticsKind.TEAM, from = AnalyticsScreen.PLAYER_DETAIL)
        viewModelScope.launch { eventChannel.send(PlayerDetailEvent.OpenTeam(teamId)) }
    }

    private fun toggleFavorite() {
        val content = uiState.value as? PlayerDetailUiState.Content ?: return
        val favorite = Favorite.Player(playerId)
        viewModelScope.launch {
            if (content.isFavorite) {
                removeFavorite(favorite)
            } else {
                addFavorite(favorite)
            }
            analytics.favoriteToggled(AnalyticsKind.PLAYER, enabled = !content.isFavorite)
        }
    }

    /**
     * Hidden until the Teams have loaded and their Leagues name the Player's Ratings Central entry; hidden for good
     * without one, or in builds that may not show Rating histories. Once the entry is known, Ratings Central is asked.
     */
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun ratingHistorySection(player: Player, teams: Flow<SectionUi<PlayerTeams>>): Flow<RatingHistorySectionUi?> {
        if (!getRatingHistory.isEnabled) {
            return flowOf(null)
        }
        return teams
            .mapNotNull { (it as? SectionUi.Loaded)?.value }
            .mapLatest { loaded -> ratingsCentralIdOf(player, loaded) }
            .onStart { emit(null) }
            .distinctUntilChanged()
            .onEach { ratingsCentralId = it }
            .flatMapLatest { ratingsCentralId ->
                if (ratingsCentralId == null) {
                    flowOf(null)
                } else {
                    combine(ratingHistoryRetry.section(onNoConnection = ::reportNoConnection) { getRatingHistory(ratingsCentralId) }, ratingHistorySpan) { history, span ->
                        RatingHistorySectionUi(history, span, since = firstDayOf(span), shareEnabled = getRatingHistory.isShareEnabled)
                    }
                }
            }
    }

    /** The Rating history is a bonus: a ranking XTTV cannot answer only hides it. */
    private suspend fun ratingsCentralIdOf(player: Player, teams: PlayerTeams): String? = try {
        getRatingsCentralId(player.id, teams.teams.map { it.leagueId })
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        Logger.withTag(TAG).w(e) { "Ratings Central entry of Player ${player.id} not found" }
        null
    }

    /** The last 12 months run from this day a year ago, so a Rating update on that day still counts. */
    private fun firstDayOf(span: RatingHistorySpan): LocalDate? = when (span) {
        RatingHistorySpan.LAST_YEAR -> clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date.minus(DatePeriod(years = 1))
        RatingHistorySpan.ALL -> null
    }

    private suspend fun loadPlayer() = try {
        getPlayer(playerId)
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        null
    }

    private data class RefreshedData(
        val club: SectionUi.Loaded<PlayerClub?>? = null,
        val teams: SectionUi.Loaded<PlayerTeams>? = null,
        val ratingHistory: SectionUi.Loaded<RatingHistory>? = null,
    )

    private data class RefreshView(val data: RefreshedData, val isRefreshing: Boolean)

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val TAG = "PlayerDetailViewModel"
    }
}
