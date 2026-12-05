package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsKind
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsScreen
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.NoOpAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.detailOpened
import at.stefanirndorfer.mobtt.core.analytics.screenView
import at.stefanirndorfer.mobtt.core.ui.RetryTrigger
import at.stefanirndorfer.mobtt.core.ui.catchUnavailable
import at.stefanirndorfer.mobtt.core.ui.refresh.PullToRefreshRunner
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.showNoConnection
import at.stefanirndorfer.mobtt.domain.user.MyTeams
import at.stefanirndorfer.mobtt.domain.user.ObserveMyTeamsUseCase
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab.models.LeagueTabAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab.models.LeagueTabEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab.models.LeagueTabUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

/** The League tab: the League of My Player's Team, or why there is none. */
class LeagueTabViewModel(
    private val observeMyTeams: ObserveMyTeamsUseCase,
    private val snackbar: SnackbarController,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    init {
        analytics.screenView(AnalyticsScreen.LEAGUE)
    }

    private val retry = RetryTrigger()

    private val refresher = PullToRefreshRunner(
        scope = viewModelScope,
        screen = AnalyticsScreen.LEAGUE,
        analytics = analytics,
        snackbar = snackbar,
        onRetry = { onAction(LeagueTabAction.RefreshRequested) },
    )

    /** What the last successful Refresh read; it replaces what the lookup showed until My Teams change or the tab loads again. */
    private val refreshed = MutableStateFlow<LeagueTabUiState?>(null)

    val uiState: StateFlow<LeagueTabUiState> = combine(
        retry.restarting {
            observeMyTeams()
                .map {
                    refreshed.value = null
                    if (it is MyTeams.NoConnection) {
                        reportNoConnection()
                    }
                    it.toUiState()
                }
                .onStart { emit(LeagueTabUiState.Loading) }
                .catchUnavailable(LeagueTabUiState.Unavailable, onNoConnection = ::reportNoConnection)
        },
        refreshed,
        refresher.isRefreshing,
    ) { state, refreshed, isRefreshing ->
        if (state is LeagueTabUiState.Teams) {
            when (val shown = refreshed ?: state) {
                is LeagueTabUiState.Teams -> shown.copy(isRefreshing = isRefreshing)
                else -> shown
            }
        } else {
            state
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), LeagueTabUiState.Loading)

    private val eventChannel = Channel<LeagueTabEvent>()
    val events: Flow<LeagueTabEvent> = eventChannel.receiveAsFlow()

    fun onAction(action: LeagueTabAction) {
        when (action) {
            LeagueTabAction.RetryClicked -> retry.retry()
            LeagueTabAction.RefreshRequested -> refresh()
            LeagueTabAction.ChoosePlayerClicked -> send(LeagueTabEvent.OpenChoosePlayer)
            is LeagueTabAction.MyPlayerClicked -> send(LeagueTabEvent.OpenPlayer(action.playerId))
            is LeagueTabAction.TeamCardClicked -> {
                analytics.detailOpened(AnalyticsKind.LEAGUE, from = AnalyticsScreen.LEAGUE)
                send(LeagueTabEvent.OpenLeague(action.leagueId, action.teamId))
            }
        }
    }

    /**
     * Reads My Player's Teams again, bypassing the cache, and keeps the cards as they were when a read fails. Only the
     * cards respond to a pull; loading, the error and the empty states ignore it, and the League of a single Team is
     * its own screen with its own pull.
     */
    private fun refresh() {
        if (uiState.value !is LeagueTabUiState.Teams) {
            return
        }
        refresher.launch {
            refreshed.value = observeMyTeams.refresh().toUiState()
        }
    }

    /** The inline "Can't load" state stays; the snackbar says why, and its Retry is the screen's own. */
    private fun reportNoConnection() = snackbar.showNoConnection(analytics, AnalyticsScreen.LEAGUE, onRetry = { onAction(LeagueTabAction.RetryClicked) })

    private fun send(event: LeagueTabEvent) {
        viewModelScope.launch { eventChannel.send(event) }
    }

    private fun MyTeams.toUiState(): LeagueTabUiState = when (this) {
        MyTeams.NoMyPlayer -> LeagueTabUiState.NoMyPlayer
        MyTeams.Unavailable, MyTeams.NoConnection -> LeagueTabUiState.Unavailable
        is MyTeams.Found -> when (teams.size) {
            0 -> LeagueTabUiState.NoTeam(playerId = player.id, playerName = player.name)
            1 -> teams.single().let { LeagueTabUiState.League(leagueId = requireNotNull(it.league).id, teamId = it.team.id) }
            else -> LeagueTabUiState.Teams(teams)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
