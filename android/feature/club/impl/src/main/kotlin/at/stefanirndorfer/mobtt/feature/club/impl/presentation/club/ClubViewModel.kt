package at.stefanirndorfer.mobtt.feature.club.impl.presentation.club

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsKind
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsScreen
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.NoOpAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.SearchEvents
import at.stefanirndorfer.mobtt.core.analytics.detailOpened
import at.stefanirndorfer.mobtt.core.analytics.favoriteToggled
import at.stefanirndorfer.mobtt.core.analytics.screenView
import at.stefanirndorfer.mobtt.core.ui.RetryTrigger
import at.stefanirndorfer.mobtt.core.ui.catchUnavailable
import at.stefanirndorfer.mobtt.core.ui.directory.AssociationClubPicker
import at.stefanirndorfer.mobtt.core.ui.refresh.PullToRefreshRunner
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.showNoConnection
import at.stefanirndorfer.mobtt.domain.club.ClubOverview
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.GetClubOverviewUseCase
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.ListAssociationClubsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListAssociationsUseCase
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.RememberPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.club.models.ClubAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.club.models.ClubEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.club.models.ClubSource
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.club.models.ClubUiState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.transformLatest
import kotlinx.coroutines.launch

class ClubViewModel(
    source: ClubSource,
    observeUserContext: ObserveUserContextUseCase,
    private val getClubOverview: GetClubOverviewUseCase,
    private val observeFavorites: ObserveFavoritesUseCase,
    private val addFavorite: AddFavoriteUseCase,
    private val removeFavorite: RemoveFavoriteUseCase,
    private val rememberPlayer: RememberPlayerUseCase,
    listAssociations: ListAssociationsUseCase,
    listAssociationClubs: ListAssociationClubsUseCase,
    private val snackbar: SnackbarController,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    init {
        analytics.screenView(AnalyticsScreen.CLUB)
    }

    private val retry = RetryTrigger()

    /** The Club found through the picker while the user has no My Club; it is shown but never saved as My Club. */
    private val pickedClubId = MutableStateFlow<String?>(null)
    private val picker = AssociationClubPicker(
        scope = viewModelScope,
        listAssociations = listAssociations,
        listAssociationClubs = listAssociationClubs,
        onClubChosen = { pickedClubId.value = it.id },
        onNoConnection = { snackbar.showNoConnection(analytics, AnalyticsScreen.CLUB) },
    )

    private val searchEvents = SearchEvents(viewModelScope, analytics, AnalyticsScreen.CLUB)

    private val clubId: Flow<String?> = when (source) {
        ClubSource.Mine -> combine(observeUserContext().map { it.club?.id }, pickedClubId) { mine, picked -> mine ?: picked }
        is ClubSource.Specific -> flowOf(source.clubId)
    }

    private val refresher = PullToRefreshRunner(
        scope = viewModelScope,
        screen = AnalyticsScreen.CLUB,
        analytics = analytics,
        snackbar = snackbar,
        onRetry = { onAction(ClubAction.RefreshRequested) },
    )

    /** What the last successful Refresh read; it replaces what the load showed until the screen loads again. */
    private val refreshed = MutableStateFlow<ClubOverview?>(null)

    val uiState: StateFlow<ClubUiState> = combine(
        retry.restarting { states() },
        refreshed,
        refresher.isRefreshing,
    ) { state, refreshed, isRefreshing ->
        if (state is ClubUiState.Content) {
            state.copy(
                overview = refreshed?.takeIf { it.club.id == state.overview.club.id } ?: state.overview,
                isRefreshing = isRefreshing,
            )
        } else {
            state
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), ClubUiState.Loading)

    // My Club resolves through XTTV too, so the stream can end at a DataUnavailable; a retry restarts it.
    @OptIn(ExperimentalCoroutinesApi::class)
    private fun states(): Flow<ClubUiState> = clubId
        .transformLatest { id ->
            if (id == null) {
                picker.state.collect { emit(ClubUiState.NoClub(it)) }
            } else {
                refreshed.value = null
                emit(ClubUiState.Loading)
                val state = load(id)
                if (state is ClubUiState.Content) {
                    observeFavorites().collect { favorites ->
                        emit(state.copy(isFavorite = Favorite.Club(id) in favorites))
                    }
                } else {
                    emit(state)
                }
            }
        }
        .catchUnavailable(ClubUiState.Error, onNoConnection = ::reportNoConnection)

    private val eventChannel = Channel<ClubEvent>()
    val events: Flow<ClubEvent> = eventChannel.receiveAsFlow()

    fun onAction(action: ClubAction) {
        when (action) {
            ClubAction.AssociationRowClicked -> picker.onAssociationRowClicked()
            ClubAction.ClubRowClicked -> picker.onClubRowClicked()
            is ClubAction.PickerQueryChanged -> {
                picker.onQueryChanged(action.query)
                searchEvents.onQueryChanged(action.query)
            }
            is ClubAction.PickerEntryClicked -> picker.onEntryClicked(action.id)
            ClubAction.PickerDismissed -> picker.onDismissed()
            is ClubAction.TeamClicked -> openTeam(action.teamId)
            is ClubAction.PlayerClicked -> openPlayer(action.player)
            ClubAction.RetryClicked -> retry.retry()
            ClubAction.RefreshRequested -> refresh()
            ClubAction.FavoriteClicked -> toggleFavorite()
        }
    }

    /**
     * Reads the Club and its Teams again, bypassing the cache. A failed read keeps the content as it was. Loading, the
     * error state and the picker ignore a pull.
     */
    private fun refresh() {
        val content = uiState.value as? ClubUiState.Content ?: return
        refresher.launch {
            refreshed.value = getClubOverview(content.overview.club.id, forceRefresh = true)
                ?: throw DataUnavailable("The Club is no longer known")
        }
    }

    private fun openTeam(teamId: String) {
        analytics.detailOpened(AnalyticsKind.TEAM, from = AnalyticsScreen.CLUB)
        viewModelScope.launch { eventChannel.send(ClubEvent.OpenTeam(teamId)) }
    }

    private fun openPlayer(player: LineupPlayer) {
        val content = uiState.value as? ClubUiState.Content ?: return
        analytics.detailOpened(AnalyticsKind.PLAYER, from = AnalyticsScreen.CLUB)
        viewModelScope.launch {
            rememberPlayer(Player(player.playerId, player.name, content.overview.club.id))
            eventChannel.send(ClubEvent.OpenPlayer(player.playerId))
        }
    }

    private fun toggleFavorite() {
        val content = uiState.value as? ClubUiState.Content ?: return
        val favorite = Favorite.Club(content.overview.club.id)
        viewModelScope.launch {
            if (content.isFavorite) {
                removeFavorite(favorite)
            } else {
                addFavorite(favorite)
            }
            analytics.favoriteToggled(AnalyticsKind.CLUB, enabled = !content.isFavorite)
        }
    }

    private suspend fun load(clubId: String): ClubUiState = try {
        getClubOverview(clubId)?.let(ClubUiState::Content) ?: ClubUiState.Error
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (e is NoConnection) {
            reportNoConnection()
        }
        ClubUiState.Error
    }

    /** The inline error stays; the snackbar says why, and its Retry is the screen's own. */
    private fun reportNoConnection() = snackbar.showNoConnection(analytics, AnalyticsScreen.CLUB, onRetry = { onAction(ClubAction.RetryClicked) })

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
