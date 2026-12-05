package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home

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
import at.stefanirndorfer.mobtt.core.ui.catchUnavailable
import at.stefanirndorfer.mobtt.core.ui.directory.PlayerDrillDown
import at.stefanirndorfer.mobtt.core.ui.directory.filteredBy
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryEntryUi
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryLoadFailure
import at.stefanirndorfer.mobtt.core.ui.directory.models.PlayerPath
import at.stefanirndorfer.mobtt.core.ui.directory.models.PlayerStep
import at.stefanirndorfer.mobtt.core.ui.directory.models.toLoadFailure
import at.stefanirndorfer.mobtt.core.ui.refresh.PullToRefreshRunner
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.showNoConnection
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.ListAssociationsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListLeaguesUseCase
import at.stefanirndorfer.mobtt.domain.club.SearchClubsUseCase
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.GetHomeNextFixtureUseCase
import at.stefanirndorfer.mobtt.domain.user.HomeContent
import at.stefanirndorfer.mobtt.domain.user.ListLeaguePlayersUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveHomeFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.RefreshHomeUseCase
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.ResolvedFavorite
import at.stefanirndorfer.mobtt.domain.user.UserContext
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.FavoritePickerUi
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
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** [path] is null while the picker lists Clubs, and the position in the Player drill-down once it is browsing Players. */
private data class PickerInput(val query: String = "", val path: PlayerPath? = null)

/** What is fetched: only a change between Clubs and a drill-down step fetches again, never a keystroke. */
private sealed interface PickerSource {
    data object Clubs : PickerSource

    data class Players(val path: PlayerPath) : PickerSource
}

private class PickerResult(val source: PickerSource, val entries: List<DirectoryEntryUi>)

private fun PickerInput.source(): PickerSource = path?.let { PickerSource.Players(it) } ?: PickerSource.Clubs

class HomeViewModel(
    private val observeUserContext: ObserveUserContextUseCase,
    private val observeHomeFavorites: ObserveHomeFavoritesUseCase,
    private val getHomeNextFixture: GetHomeNextFixtureUseCase,
    private val refreshHome: RefreshHomeUseCase,
    private val observeFavorites: ObserveFavoritesUseCase,
    private val addFavorite: AddFavoriteUseCase,
    private val removeFavorite: RemoveFavoriteUseCase,
    private val searchClubs: SearchClubsUseCase,
    listAssociations: ListAssociationsUseCase,
    listLeagues: ListLeaguesUseCase,
    listLeaguePlayers: ListLeaguePlayersUseCase,
    private val snackbar: SnackbarController,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    init {
        analytics.screenView(AnalyticsScreen.HOME)
    }

    private val searchEvents = SearchEvents(viewModelScope, analytics, AnalyticsScreen.HOME)
    private val drillDown = PlayerDrillDown(listAssociations, listLeagues, listLeaguePlayers, onFailure = ::onDrillDownFailure)
    private val pickerInput = MutableStateFlow<PickerInput?>(null)

    /** Why the picker's current list is empty, when it could not load; cleared whenever a list is fetched again. */
    private val pickerFailure = MutableStateFlow<DirectoryLoadFailure?>(null)
    private var loaded: PickerResult? = null

    @OptIn(ExperimentalCoroutinesApi::class)
    private val pickerResult: Flow<PickerResult?> = pickerInput
        .map { it?.source() }
        .distinctUntilChanged()
        .flatMapLatest { source ->
            pickerFailure.value = null
            source?.let { load(it).map { entries -> PickerResult(it, entries).also { result -> loaded = result } } } ?: flowOf(null)
        }

    /** What the picker is showing: what is open, what was fetched for it, and why that is empty when it could not load. */
    private val pickerState = combine(pickerInput, pickerResult, pickerFailure, ::Triple)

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
        observeFavorites(),
        pickerState,
        combine(refresher.isRefreshing, lines, ::Pair),
    ) { selection, resolved, favorites, (input, result, failure), (isRefreshing, knownLines) ->
        val cards = cardsOf(selection, resolved)
        HomeUiState(
            isLoading = false,
            selection = selection,
            favorites = resolved,
            nextFixtures = cards.associateWith { knownLines[it] ?: NextFixtureLineUi.Loading },
            picker = input?.let { toPickerUi(it, result, favorites, failure) },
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
            HomeAction.AddFavoriteClicked -> pickerInput.value = PickerInput()
            is HomeAction.HeroPlayerClicked -> openPlayer(action.playerId)
            is HomeAction.HeroClubClicked -> openClub(action.clubId)
            is HomeAction.FavoriteClubClicked -> openClub(action.clubId)
            is HomeAction.FavoritePlayerClicked -> openPlayer(action.playerId)
            is HomeAction.FavoriteTeamClicked -> openTeam(action.teamId)
            is HomeAction.PickerQueryChanged -> {
                pickerInput.update { it?.copy(query = action.query) }
                searchEvents.onQueryChanged(action.query)
            }
            HomeAction.PickerBrowsePlayersClicked -> pickerInput.update { it?.copy(query = "", path = PlayerPath()) }
            is HomeAction.PickerPlayerClicked -> choosePlayerEntry(action.id)
            is HomeAction.PickerClubClicked -> toggle(Favorite.Club(action.id))
            HomeAction.PickerBackClicked -> pickerInput.update { goBack(it) }
            HomeAction.PickerDismissed -> pickerInput.value = null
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

    /** One step back through the Player drill-down; from its first step back to the Clubs, and from the Clubs the picker closes. */
    private fun goBack(input: PickerInput?): PickerInput? {
        val path = input?.path ?: return null
        return input.copy(query = "", path = path.back())
    }

    private fun choosePlayerEntry(id: String) {
        val input = pickerInput.value ?: return
        val path = input.path ?: return
        if (path.step == PlayerStep.PLAYER) {
            toggle(Favorite.Player(id))
            return
        }
        // An Association or League was chosen: the next step lists what is inside it.
        val entry = loaded?.takeIf { it.source == input.source() }?.entries?.firstOrNull { it.id == id } ?: return
        val next = path.enter(entry) ?: return
        pickerInput.update { current -> current?.takeIf { it.source() == input.source() }?.copy(query = "", path = next) ?: current }
    }

    /** An unreachable XTTV reads as no results rather than ending the picker's stream. */
    private fun load(source: PickerSource): Flow<List<DirectoryEntryUi>> = when (source) {
        PickerSource.Clubs -> flow {
            emit(
                try {
                    searchClubs("").map { DirectoryEntryUi(it.id, it.name, subtitle = null, selected = false) }
                } catch (e: DataUnavailable) {
                    onDrillDownFailure(e.toLoadFailure())
                    emptyList()
                },
            )
        }
        is PickerSource.Players -> drillDown.load(source.path)
    }

    /** A picker list that could not load says why in the sheet; no connection also raises the snackbar. */
    private fun onDrillDownFailure(failure: DirectoryLoadFailure) {
        pickerFailure.value = failure
        if (failure == DirectoryLoadFailure.NoConnection) {
            reportNoConnection()
        }
    }

    /** Home has no retry of its own, so the snackbar only says why Home or its picker came up empty. */
    private fun reportNoConnection() = snackbar.showNoConnection(analytics, AnalyticsScreen.HOME)

    private fun toggle(favorite: Favorite) {
        viewModelScope.launch {
            val wasFavorite = favorite in observeFavorites().first()
            if (wasFavorite) {
                removeFavorite(favorite)
            } else {
                addFavorite(favorite)
            }
            analytics.favoriteToggled(favorite.analyticsKind(), enabled = !wasFavorite)
        }
    }

    private fun toPickerUi(input: PickerInput, result: PickerResult?, favorites: Set<Favorite>, failure: DirectoryLoadFailure?): FavoritePickerUi {
        // A result fetched for another step must not be shown, or its ids would be toggled as the wrong kind of Favorite.
        val entries = result?.takeIf { it.source == input.source() }?.entries.orEmpty().filteredBy(input.query)
        val path = input.path ?: return FavoritePickerUi(
            query = input.query,
            clubs = entries.map { it.copy(selected = Favorite.Club(it.id) in favorites) },
            failure = failure,
        )
        return FavoritePickerUi(
            query = input.query,
            clubs = emptyList(),
            step = path.step,
            breadcrumb = path.breadcrumb,
            entries = entries.map { it.copy(selected = path.step == PlayerStep.PLAYER && Favorite.Player(it.id) in favorites) },
            failure = failure,
        )
    }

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
