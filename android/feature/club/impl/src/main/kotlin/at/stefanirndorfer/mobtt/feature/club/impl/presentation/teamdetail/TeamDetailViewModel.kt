package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsKind
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsScreen
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.NoOpAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.detailOpened
import at.stefanirndorfer.mobtt.core.analytics.favoriteToggled
import at.stefanirndorfer.mobtt.core.analytics.noConnectionShown
import at.stefanirndorfer.mobtt.core.analytics.screenView
import at.stefanirndorfer.mobtt.core.analytics.teamShareTapped
import at.stefanirndorfer.mobtt.core.ui.RetryTrigger
import at.stefanirndorfer.mobtt.core.ui.refresh.PullToRefreshRunner
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.domain.club.GetTeamDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import at.stefanirndorfer.mobtt.domain.club.TeamDetail
import at.stefanirndorfer.mobtt.domain.club.TeamSharing
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.RememberPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamDetailAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamDetailEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamDetailUiState
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamShare
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class TeamDetailViewModel(
    private val teamId: String,
    private val getTeamDetail: GetTeamDetailUseCase,
    private val observeFavorites: ObserveFavoritesUseCase,
    private val addFavorite: AddFavoriteUseCase,
    private val removeFavorite: RemoveFavoriteUseCase,
    private val rememberPlayer: RememberPlayerUseCase,
    private val snackbar: SnackbarController,
    private val teamSharing: TeamSharing,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
    private val links: FixtureLinks = FixtureLinks(host = null, sharingEnabled = false),
) : ViewModel() {
    init {
        analytics.screenView(AnalyticsScreen.TEAM_DETAIL)
    }

    private val retry = RetryTrigger()

    private val refresher = PullToRefreshRunner(
        scope = viewModelScope,
        screen = AnalyticsScreen.TEAM_DETAIL,
        analytics = analytics,
        snackbar = snackbar,
        onRetry = { onAction(TeamDetailAction.RefreshRequested) },
    )

    /** What the last successful Refresh read; it replaces what the load showed. A Retry drops it. */
    private val refreshed = MutableStateFlow<TeamDetail?>(null)

    val uiState: StateFlow<TeamDetailUiState> = combine(
        retry.restarting {
            flow {
                emit(TeamDetailUiState.Loading)
                val state = load()
                if (state is TeamDetailUiState.Content) {
                    observeFavorites().collect { favorites ->
                        emit(state.copy(isFavorite = Favorite.Team(teamId) in favorites))
                    }
                } else {
                    emit(state)
                }
            }
        },
        refreshed,
        refresher.isRefreshing,
    ) { state, fresh, isRefreshing ->
        if (state is TeamDetailUiState.Content) {
            state.copy(detail = fresh ?: state.detail, isRefreshing = isRefreshing)
        } else {
            state
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), TeamDetailUiState.Loading)

    private val eventChannel = Channel<TeamDetailEvent>()
    val events: Flow<TeamDetailEvent> = eventChannel.receiveAsFlow()

    fun onAction(action: TeamDetailAction) {
        when (action) {
            TeamDetailAction.RetryClicked -> retryFromScratch()
            TeamDetailAction.RefreshRequested -> refresh()
            TeamDetailAction.FavoriteClicked -> toggleFavorite()
            TeamDetailAction.ShareClicked -> shareTeam()
            is TeamDetailAction.LeagueClicked -> openLeague(action.leagueId)
            is TeamDetailAction.PlayerClicked -> openPlayer(action.player)
        }
    }

    private fun retryFromScratch() {
        refreshed.value = null
        retry.retry()
    }

    /**
     * Reads the Team again, bypassing the cache for the standing, the Fixtures and the lineup. A failed read keeps
     * everything as it was. Loading and the error state ignore a pull.
     */
    private fun refresh() {
        if (uiState.value !is TeamDetailUiState.Content) {
            return
        }
        refresher.launch {
            refreshed.value = getTeamDetail(teamId, forceRefresh = true) ?: throw DataUnavailable("Team $teamId is no longer available")
        }
    }

    private fun openLeague(leagueId: String) {
        analytics.detailOpened(AnalyticsKind.LEAGUE, from = AnalyticsScreen.TEAM_DETAIL)
        viewModelScope.launch { eventChannel.send(TeamDetailEvent.OpenLeague(leagueId, teamId)) }
    }

    private fun openPlayer(player: LineupPlayer) {
        val content = uiState.value as? TeamDetailUiState.Content ?: return
        analytics.detailOpened(AnalyticsKind.PLAYER, from = AnalyticsScreen.TEAM_DETAIL)
        viewModelScope.launch {
            rememberPlayer(Player(player.playerId, player.name, content.detail.team.clubId))
            eventChannel.send(TeamDetailEvent.OpenPlayer(player.playerId))
        }
    }

    private fun shareTeam() {
        val content = uiState.value as? TeamDetailUiState.Content ?: return
        if (!content.canShare) {
            return
        }
        val detail = content.detail
        analytics.teamShareTapped()
        val share = TeamShare(
            teamName = detail.team.name,
            clubName = detail.clubName,
            leagueName = detail.league?.name,
            standing = detail.standing,
            nextFixture = detail.nextFixture as? NextFixture.Scheduled,
        )
        viewModelScope.launch { eventChannel.send(TeamDetailEvent.ShareTeam(share, links.teamLinkTo(teamId))) }
    }

    private fun toggleFavorite() {
        val content = uiState.value as? TeamDetailUiState.Content ?: return
        val favorite = Favorite.Team(teamId)
        viewModelScope.launch {
            if (content.isFavorite) {
                removeFavorite(favorite)
            } else {
                addFavorite(favorite)
            }
            analytics.favoriteToggled(AnalyticsKind.TEAM, enabled = !content.isFavorite)
        }
    }

    private suspend fun load(): TeamDetailUiState = try {
        getTeamDetail(teamId)?.let { TeamDetailUiState.Content(it, shareEnabled = teamSharing.enabled) } ?: TeamDetailUiState.Error
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (e is NoConnection) {
            reportNoConnection()
        }
        TeamDetailUiState.Error
    }

    /** The inline error stays; the snackbar says why, and its Retry is the screen's own. */
    private fun reportNoConnection() {
        if (snackbar.show(SnackbarMessage.noConnection(onRetry = { onAction(TeamDetailAction.RetryClicked) }))) {
            analytics.noConnectionShown(AnalyticsScreen.TEAM_DETAIL)
        }
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
