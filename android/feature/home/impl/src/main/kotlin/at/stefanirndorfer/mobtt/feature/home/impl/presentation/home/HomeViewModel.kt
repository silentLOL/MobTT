package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsKind
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsScreen
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.NoOpAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.detailOpened
import at.stefanirndorfer.mobtt.core.analytics.screenView
import at.stefanirndorfer.mobtt.core.ui.catchUnavailable
import at.stefanirndorfer.mobtt.core.ui.refresh.PullToRefreshRunner
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.showNoConnection
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.GetHomeNextFixtureUseCase
import at.stefanirndorfer.mobtt.domain.user.HomeContent
import at.stefanirndorfer.mobtt.domain.user.ObserveHomeFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.RefreshHomeUseCase
import at.stefanirndorfer.mobtt.domain.user.ResolvedFavorite
import at.stefanirndorfer.mobtt.domain.user.UserContext
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeAction
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeEvent
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeSelectionUi
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeUiState
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.NextFixtureLineUi
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

class HomeViewModel(
    private val observeUserContext: ObserveUserContextUseCase,
    private val observeHomeFavorites: ObserveHomeFavoritesUseCase,
    private val getHomeNextFixture: GetHomeNextFixtureUseCase,
    private val refreshHome: RefreshHomeUseCase,
    private val snackbar: SnackbarController,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    init {
        analytics.screenView(AnalyticsScreen.HOME)
    }

    private val refresher = PullToRefreshRunner(
        scope = viewModelScope,
        screen = AnalyticsScreen.HOME,
        analytics = analytics,
        snackbar = snackbar,
        onRetry = { onAction(HomeAction.RefreshRequested) },
    )

    /** Counts the successful Refreshes: each one reads the hero and the Favorites again, now from the cache the Refresh filled. */
    private val refreshes = MutableStateFlow(0)

    /** The lines already known, by card. A card without an entry is loading; entries of cards that left the screen are dropped. */
    private val lines = MutableStateFlow<Map<Favorite, NextFixtureLineUi>>(emptyMap())
    private val linesLoading = mutableSetOf<Favorite>()

    @OptIn(ExperimentalCoroutinesApi::class)
    private val baseState: Flow<HomeUiState> = combine(
        refreshes.flatMapLatest {
            observeUserContext().map { it.toSelectionUi() }.catchUnavailable(HomeSelectionUi.Unavailable, onNoConnection = ::reportNoConnection)
        },
        refreshes.flatMapLatest { observeHomeFavorites().catchUnavailable(emptyList(), onNoConnection = ::reportNoConnection) },
        combine(refresher.isRefreshing, lines, ::Pair),
    ) { selection, resolved, (isRefreshing, knownLines) ->
        val cards = cardsOf(selection, resolved)
        HomeUiState(
            isLoading = false,
            selection = selection,
            favorites = resolved,
            nextFixtures = cards.associateWith { knownLines[it] ?: NextFixtureLineUi.Loading },
            isRefreshing = isRefreshing,
        )
    }.onEach { loadMissingLines(it.nextFixtures) }

    val uiState: StateFlow<HomeUiState> = baseState
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), HomeUiState(isLoading = true))

    private val eventChannel = Channel<HomeEvent>()
    val events: Flow<HomeEvent> = eventChannel.receiveAsFlow()

    fun onAction(action: HomeAction) {
        when (action) {
            HomeAction.RefreshRequested -> refresh()
            HomeAction.ChoosePlayerClicked -> viewModelScope.launch { eventChannel.send(HomeEvent.OpenChoosePlayer) }
            HomeAction.ChooseClubClicked -> viewModelScope.launch { eventChannel.send(HomeEvent.OpenChooseClub) }
            is HomeAction.NextFixtureClicked -> openFixture(action.fixtureId)
            HomeAction.AddFavoriteClicked -> viewModelScope.launch { eventChannel.send(HomeEvent.OpenChooseFavorite) }
            is HomeAction.HeroPlayerClicked -> openPlayer(action.playerId)
            is HomeAction.HeroClubClicked -> openClub(action.clubId)
            is HomeAction.FavoriteClubClicked -> openClub(action.clubId)
            is HomeAction.FavoritePlayerClicked -> openPlayer(action.playerId)
            is HomeAction.FavoriteTeamClicked -> openTeam(action.teamId)
        }
    }

    /**
     * Reads the hero and the Favorites again from XTTV, bypassing the cache. A failed read keeps everything as it was.
     * Loading ignores a pull; Home has no full-screen error, so a hero that could not load can be pulled again.
     */
    private fun refresh() {
        if (uiState.value.isLoading) {
            return
        }
        refresher.launch {
            val content = refreshHome()
            lines.value = content.toLines()
            refreshes.update { it + 1 }
        }
    }

    private fun openPlayer(playerId: String) {
        analytics.detailOpened(AnalyticsKind.PLAYER, from = AnalyticsScreen.HOME)
        viewModelScope.launch { eventChannel.send(HomeEvent.OpenPlayer(playerId)) }
    }

    private fun openClub(clubId: String) {
        analytics.detailOpened(AnalyticsKind.CLUB, from = AnalyticsScreen.HOME)
        viewModelScope.launch { eventChannel.send(HomeEvent.OpenClub(clubId)) }
    }

    private fun openFixture(fixtureId: String) {
        analytics.detailOpened(AnalyticsKind.FIXTURE, from = AnalyticsScreen.HOME)
        viewModelScope.launch { eventChannel.send(HomeEvent.OpenFixture(fixtureId)) }
    }

    private fun openTeam(teamId: String) {
        analytics.detailOpened(AnalyticsKind.TEAM, from = AnalyticsScreen.HOME)
        viewModelScope.launch { eventChannel.send(HomeEvent.OpenTeam(teamId)) }
    }

    /** The cards on screen: the hero first, then the Favorites. */
    private fun cardsOf(selection: HomeSelectionUi, favorites: List<ResolvedFavorite>): List<Favorite> = listOfNotNull(
        when (selection) {
            is HomeSelectionUi.Player -> selection.card
            is HomeSelectionUi.Club -> selection.card
            HomeSelectionUi.None, HomeSelectionUi.Unavailable -> null
        },
    ) + favorites.map { it.favorite }

    /** Cards that left the screen lose their line; each card still loading gets its own read, so lines arrive independently. */
    private fun loadMissingLines(shown: Map<Favorite, NextFixtureLineUi>) {
        lines.update { known -> known.filterKeys { it in shown } }
        shown.filterValues { it == NextFixtureLineUi.Loading }.keys.filter { linesLoading.add(it) }.forEach { card ->
            viewModelScope.launch {
                val line = try {
                    getHomeNextFixture(card)?.let { NextFixtureLineUi.Loaded(it) } ?: NextFixtureLineUi.Hidden
                } catch (e: CancellationException) {
                    throw e
                } catch (e: DataUnavailable) {
                    // No names or URLs, and not the throwable: a DataUnavailable message carries the XTTV address.
                    Logger.withTag("HomeViewModel").w { "The Next Fixture of a ${card.analyticsKind()} card could not be read (${e::class.simpleName})" }
                    NextFixtureLineUi.Hidden
                } finally {
                    linesLoading.remove(card)
                }
                // A Refresh that finished meanwhile has the newer answer.
                lines.update { known -> known.takeIf { card in it } ?: (known + (card to line)) }
            }
        }
    }

    private fun HomeContent.toLines(): Map<Favorite, NextFixtureLineUi> = nextFixtures.associate { (card, next) ->
        card to (next?.let { NextFixtureLineUi.Loaded(it) } ?: NextFixtureLineUi.Hidden)
    }

    /** Home has no retry of its own, so the snackbar only says why Home came up empty. */
    private fun reportNoConnection() = snackbar.showNoConnection(analytics, AnalyticsScreen.HOME)

    private fun UserContext.toSelectionUi(): HomeSelectionUi = when (this) {
        UserContext.None -> HomeSelectionUi.None
        is UserContext.MyPlayer -> HomeSelectionUi.Player(player.name, club.name, association.code, player.id)
        is UserContext.MyClub -> HomeSelectionUi.Club(club.name, association.code, club.id)
    }

    private fun Favorite.analyticsKind() = when (this) {
        is Favorite.Player -> AnalyticsKind.PLAYER
        is Favorite.Club -> AnalyticsKind.CLUB
        is Favorite.Team -> AnalyticsKind.TEAM
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
    }
}
