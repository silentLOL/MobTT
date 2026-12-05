package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsKind
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsScreen
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTab
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.NoOpAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.detailOpened
import at.stefanirndorfer.mobtt.core.analytics.leagueDetailTabSelected
import at.stefanirndorfer.mobtt.core.analytics.leagueTableShareTapped
import at.stefanirndorfer.mobtt.core.analytics.screenView
import at.stefanirndorfer.mobtt.core.ui.RetryTrigger
import at.stefanirndorfer.mobtt.core.ui.refresh.PullToRefreshRunner
import at.stefanirndorfer.mobtt.core.ui.section.SectionUi
import at.stefanirndorfer.mobtt.core.ui.section.lazySection
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.showNoConnection
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.domain.club.GetLeagueDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.GetLeagueFixturesUseCase
import at.stefanirndorfer.mobtt.domain.club.LeagueDetail
import at.stefanirndorfer.mobtt.domain.club.LeagueTableSharing
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import at.stefanirndorfer.mobtt.domain.user.GetPlayerRankingUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.PlayerRankingRow
import at.stefanirndorfer.mobtt.domain.user.RememberPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.UserContext
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailTab
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailUiState
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueFixtureList
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueTableShare
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Clock

class LeagueDetailViewModel(
    private val leagueId: String,
    private val highlightTeamId: String?,
    private val openedFromTeamId: String?,
    private val getLeagueDetail: GetLeagueDetailUseCase,
    private val getLeagueFixtures: GetLeagueFixturesUseCase,
    private val getPlayerRanking: GetPlayerRankingUseCase,
    observeUserContext: ObserveUserContextUseCase,
    private val rememberPlayer: RememberPlayerUseCase,
    private val snackbar: SnackbarController,
    private val leagueTableSharing: LeagueTableSharing,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
    private val links: FixtureLinks = FixtureLinks(host = null, sharingEnabled = false),
    reportsScreenView: Boolean = true,
    private val clock: Clock = Clock.System,
) : ViewModel() {
    init {
        if (reportsScreenView) {
            analytics.screenView(AnalyticsScreen.LEAGUE_DETAIL)
        }
    }

    private val retry = RetryTrigger()

    private val onlyTeamFixtures = MutableStateFlow(false)

    private val myPlayerId: Flow<String?> = observeUserContext()
        .map { (it as? UserContext.MyPlayer)?.player?.id }
        .onStart { emit(null) }
        .catch { emit(null) }

    private val selectedTab = MutableStateFlow(LeagueDetailTab.Standings)

    private val chosenFixtureList = MutableStateFlow<LeagueFixtureList?>(null)

    private val fixtures = retry.lazySection(selectedTab.map { it == LeagueDetailTab.Fixtures }, onNoConnection = ::reportNoConnection) { getLeagueFixtures(leagueId) }

    private val ranking = retry.lazySection(selectedTab.map { it == LeagueDetailTab.Ranking }, onNoConnection = ::reportNoConnection) { getPlayerRanking(leagueId) }

    private val refresher = PullToRefreshRunner(
        scope = viewModelScope,
        screen = AnalyticsScreen.LEAGUE_DETAIL,
        analytics = analytics,
        snackbar = snackbar,
        onRetry = { onAction(LeagueDetailAction.RefreshRequested) },
    )

    /** What the last successful Refresh read; it replaces what the load and the lazy sections showed. A Retry drops it. */
    private val refreshed = MutableStateFlow(RefreshedData())

    private val refreshView = combine(refreshed, refresher.isRefreshing, ::RefreshView)

    val uiState: StateFlow<LeagueDetailUiState> = combine(
        retry.restarting {
            flow {
                emit(LeagueDetailUiState.Loading)
                emit(load())
            }
        },
        combine(fixtures, selectedTab, onlyTeamFixtures, chosenFixtureList, ::FixturesPageState),
        ranking,
        myPlayerId,
        refreshView,
    ) { state, page, ranking, myPlayer, refresh ->
        if (state is LeagueDetailUiState.Content) {
            state.copy(
                detail = refresh.data.detail ?: state.detail,
                fixtures = refresh.data.fixtures?.let { SectionUi.Loaded(it) } ?: page.fixtures,
                onlyTeamFixtures = page.onlyTeam,
                chosenFixtureList = page.chosenList,
                ranking = refresh.data.ranking?.let { SectionUi.Loaded(it) } ?: ranking,
                selectedTab = page.tab,
                myPlayerId = myPlayer,
                isRefreshing = refresh.isRefreshing,
            )
        } else {
            state
        }
    }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), LeagueDetailUiState.Loading)

    private val eventChannel = Channel<LeagueDetailEvent>()
    val events: Flow<LeagueDetailEvent> = eventChannel.receiveAsFlow()

    fun onAction(action: LeagueDetailAction) {
        when (action) {
            LeagueDetailAction.RetryClicked -> retryFromScratch()
            LeagueDetailAction.RefreshRequested -> refresh()
            LeagueDetailAction.ShareClicked -> shareTable()
            is LeagueDetailAction.OnlyTeamFixturesToggled -> onlyTeamFixtures.value = action.enabled
            is LeagueDetailAction.TeamClicked -> openTeam(action.teamId)
            is LeagueDetailAction.FixtureInfoClicked -> openFixture(action.fixtureId)
            is LeagueDetailAction.PlayerClicked -> openPlayer(action.playerId)
            is LeagueDetailAction.TabSelected -> selectTab(action.tab)
            is LeagueDetailAction.FixtureListSelected -> chosenFixtureList.value = action.list
        }
    }

    private fun retryFromScratch() {
        refreshed.value = RefreshedData()
        retry.retry()
    }

    /**
     * Reads the standings and the pages already opened again, bypassing the cache. Pages never opened stay unloaded, and
     * a failed read keeps everything as it was. Loading and the error state ignore a pull.
     */
    private fun refresh() {
        val content = uiState.value as? LeagueDetailUiState.Content ?: return
        refresher.launch {
            val data = coroutineScope {
                val detail = async { getLeagueDetail(leagueId, forceRefresh = true) }
                val fixtures = if (content.fixtures is SectionUi.Loaded) {
                    async { getLeagueFixtures(leagueId, forceRefresh = true) }
                } else {
                    null
                }
                val ranking = if (content.ranking is SectionUi.Loaded) {
                    async { getPlayerRanking(leagueId, forceRefresh = true) }
                } else {
                    null
                }
                RefreshedData(detail.await(), fixtures?.await(), ranking?.await())
            }
            refreshed.update { RefreshedData(data.detail ?: it.detail, data.fixtures ?: it.fixtures, data.ranking ?: it.ranking) }
        }
    }

    private fun shareTable() {
        val content = uiState.value as? LeagueDetailUiState.Content ?: return
        if (!content.canShare) {
            return
        }
        analytics.leagueTableShareTapped()
        val share = LeagueTableShare(
            leagueName = content.detail.league.name,
            standings = content.detail.standings,
            highlightTeamId = content.highlightTeamId,
            highlightIsMyTeam = content.highlightIsMyTeam,
            drawnOn = clock.now().toLocalDateTime(TimeZone.currentSystemDefault()).date,
        )
        viewModelScope.launch { eventChannel.send(LeagueDetailEvent.ShareLeagueTable(share, links.leagueLinkTo(leagueId))) }
    }

    private fun selectTab(tab: LeagueDetailTab) {
        if (selectedTab.getAndUpdate { tab } != tab) {
            analytics.leagueDetailTabSelected(tab.analyticsValue)
        }
    }

    private fun openTeam(teamId: String) {
        analytics.detailOpened(AnalyticsKind.TEAM, from = AnalyticsScreen.LEAGUE_DETAIL)
        viewModelScope.launch { eventChannel.send(LeagueDetailEvent.OpenTeam(teamId)) }
    }

    private fun openFixture(fixtureId: String) {
        analytics.detailOpened(AnalyticsKind.FIXTURE, from = AnalyticsScreen.LEAGUE_DETAIL)
        viewModelScope.launch { eventChannel.send(LeagueDetailEvent.OpenFixture(fixtureId)) }
    }

    /**
     * XTTV cannot look a Player up by ID, so the ranked Player is saved before their screen opens, as the Team and Club
     * screens do; otherwise the Player screen would find nothing.
     */
    private fun openPlayer(playerId: String) {
        analytics.detailOpened(AnalyticsKind.PLAYER, from = AnalyticsScreen.LEAGUE_DETAIL)
        val ranked = ((uiState.value as? LeagueDetailUiState.Content)?.ranking as? SectionUi.Loaded)?.value
            ?.firstOrNull { it.ranked.player.id == playerId }
            ?.ranked
            ?.player
        viewModelScope.launch {
            ranked?.let { rememberPlayer(it) }
            eventChannel.send(LeagueDetailEvent.OpenPlayer(playerId))
        }
    }

    private suspend fun load(): LeagueDetailUiState = try {
        getLeagueDetail(leagueId)?.let { LeagueDetailUiState.Content(it, highlightTeamId, openedFromTeamId = openedFromTeamId, shareEnabled = leagueTableSharing.enabled) } ?: LeagueDetailUiState.Error
    } catch (e: CancellationException) {
        throw e
    } catch (e: Exception) {
        if (e is NoConnection) {
            reportNoConnection()
        }
        LeagueDetailUiState.Error
    }

    /**
     * The League and its pages that failed together produce one snackbar (the controller drops a repeat). Its Retry
     * reloads the League and only the pages already opened, as the inline retry does.
     */
    private fun reportNoConnection() = snackbar.showNoConnection(analytics, AnalyticsScreen.LEAGUE_DETAIL, onRetry = { onAction(LeagueDetailAction.RetryClicked) })

    private val LeagueDetailTab.analyticsValue: String
        get() = when (this) {
            LeagueDetailTab.Standings -> AnalyticsTab.STANDINGS
            LeagueDetailTab.Fixtures -> AnalyticsTab.FIXTURES
            LeagueDetailTab.Ranking -> AnalyticsTab.RANKING
        }

    private data class RefreshedData(
        val detail: LeagueDetail? = null,
        val fixtures: List<Fixture>? = null,
        val ranking: List<PlayerRankingRow>? = null,
    )

    private data class RefreshView(val data: RefreshedData, val isRefreshing: Boolean)

    private data class FixturesPageState(
        val fixtures: SectionUi<List<Fixture>>,
        val tab: LeagueDetailTab,
        val onlyTeam: Boolean,
        val chosenList: LeagueFixtureList?,
    )

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
