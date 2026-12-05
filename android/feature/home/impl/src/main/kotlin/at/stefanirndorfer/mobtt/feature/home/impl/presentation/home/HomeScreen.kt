package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.ObserveAsEvents
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSectionHeader
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.HomeNextFixture
import at.stefanirndorfer.mobtt.domain.user.ResolvedFavorite
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeAction
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeEvent
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeSelectionUi
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.HomeUiState
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.NextFixtureLineUi
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.views.FavoritePickerSheet
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.views.FavoriteRowView
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.views.HomeSkeletonView
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.views.MySelectionView
import org.koin.androidx.compose.koinViewModel
import kotlin.time.Instant

@Composable
fun HomeRoute(
    onChoosePlayer: () -> Unit,
    onChooseClub: () -> Unit,
    onOpenClub: (String) -> Unit,
    onOpenPlayer: (String) -> Unit,
    onOpenTeam: (String) -> Unit,
    onOpenFixture: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = koinViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            HomeEvent.OpenChoosePlayer -> onChoosePlayer()
            HomeEvent.OpenChooseClub -> onChooseClub()
            is HomeEvent.OpenClub -> onOpenClub(event.clubId)
            is HomeEvent.OpenPlayer -> onOpenPlayer(event.playerId)
            is HomeEvent.OpenTeam -> onOpenTeam(event.teamId)
            is HomeEvent.OpenFixture -> onOpenFixture(event.fixtureId)
        }
    }
    HomeScreen(state = uiState, onAction = viewModel::onAction, modifier = modifier)
}

@Composable
fun HomeScreen(
    state: HomeUiState,
    onAction: (HomeAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (state.isLoading) {
        HomeSkeletonView(stringResource(R.string.home_loading_cd), modifier)
    } else {
        PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(HomeAction.RefreshRequested) },
            modifier = modifier,
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(BatDesign.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
            ) {
                MySelectionView(
                    selection = state.selection,
                    onChoosePlayerClick = { onAction(HomeAction.ChoosePlayerClicked) },
                    onChooseClubClick = { onAction(HomeAction.ChooseClubClicked) },
                    onPlayerClick = { onAction(HomeAction.HeroPlayerClicked(it)) },
                    onClubClick = { onAction(HomeAction.HeroClubClicked(it)) },
                    nextFixture = when (val selection = state.selection) {
                        is HomeSelectionUi.Player -> state.lineOf(selection.card)
                        is HomeSelectionUi.Club -> state.lineOf(selection.card)
                        HomeSelectionUi.None, HomeSelectionUi.Unavailable -> NextFixtureLineUi.Hidden
                    },
                    onNextFixtureClick = { onAction(HomeAction.NextFixtureClicked(it)) },
                )
                Column {
                    BatSectionHeader(
                        title = stringResource(R.string.home_favorites_title),
                        actionLabel = stringResource(R.string.home_favorites_add_button),
                        onAction = { onAction(HomeAction.AddFavoriteClicked) },
                    )
                    if (state.favorites.isEmpty()) {
                        Text(
                            text = stringResource(R.string.home_favorites_empty_body),
                            color = BatDesign.colors.textSecondary,
                            style = BatDesign.typography.body,
                        )
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
                        state.favorites.forEach { favorite ->
                            FavoriteRowView(
                                favorite = favorite,
                                nextFixture = state.lineOf(favorite.favorite),
                                onNextFixtureClick = { onAction(HomeAction.NextFixtureClicked(it)) },
                                onClick = when (val item = favorite.favorite) {
                                    is Favorite.Club -> {
                                        { onAction(HomeAction.FavoriteClubClicked(item.id)) }
                                    }
                                    is Favorite.Team -> {
                                        { onAction(HomeAction.FavoriteTeamClicked(item.id)) }
                                    }
                                    is Favorite.Player -> {
                                        { onAction(HomeAction.FavoritePlayerClicked(item.id)) }
                                    }
                                },
                            )
                        }
                    }
                }
            }
        }
    }
    if (state.picker != null) {
        FavoritePickerSheet(
            picker = state.picker,
            onQueryChange = { onAction(HomeAction.PickerQueryChanged(it)) },
            onBrowsePlayersClick = { onAction(HomeAction.PickerBrowsePlayersClicked) },
            onPlayerClick = { onAction(HomeAction.PickerPlayerClicked(it)) },
            onClubClick = { onAction(HomeAction.PickerClubClicked(it)) },
            onBackClick = { onAction(HomeAction.PickerBackClicked) },
            onDismiss = { onAction(HomeAction.PickerDismissed) },
        )
    }
}

private val previewFixture = Fixture(
    id = "f",
    homeTeamId = "t1",
    homeTeamName = "TTC Olympic 1",
    awayTeamId = "t2",
    awayTeamName = "SK VÖEST Wien 1",
    startsAt = Instant.fromEpochSeconds(1_800_000_000),
    venue = null,
    status = FixtureStatus.Scheduled,
)

private val previewNext = NextFixture.Scheduled(previewFixture, "SK VÖEST Wien 1", isHome = true)

private val loadedState = HomeUiState(
    selection = HomeSelectionUi.Player("Michael Huber", "TTC Olympic", "WTTV", "p1"),
    favorites = listOf(
        ResolvedFavorite(Favorite.Player("gruber"), "Anna Gruber", "TTC Olympic"),
        ResolvedFavorite(Favorite.Club("nussdorf"), "Nussdorf TTC", "WTTV"),
    ),
    nextFixtures = mapOf(
        Favorite.Player("p1") to NextFixtureLineUi.Loaded(HomeNextFixture(previewNext, "TTC Olympic 1", "TTC Olympic")),
        Favorite.Player("gruber") to NextFixtureLineUi.Loading,
        Favorite.Club("nussdorf") to NextFixtureLineUi.Loaded(HomeNextFixture(NextFixture.FreeWeek, null, null)),
    ),
)

@BatScreenPreview
@Composable
private fun HomeScreenLoadingPreview() {
    BatPreviewSurface {
        HomeScreen(state = HomeUiState(isLoading = true), onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun HomeScreenEmptyPreview() {
    BatPreviewSurface {
        HomeScreen(state = HomeUiState(), onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun HomeScreenLoadedPreview() {
    BatPreviewSurface {
        HomeScreen(state = loadedState, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun HomeScreenRefreshingPreview() {
    BatPreviewSurface {
        HomeScreen(state = loadedState.copy(isRefreshing = true), onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun HomeScreenLongNamePreview() {
    BatPreviewSurface {
        HomeScreen(
            state = HomeUiState(
                selection = HomeSelectionUi.Player(
                    "Katharina Habsburg-Lothringen-Esterházy",
                    "Union Tischtennisclub St. Pölten Nord-West",
                    "Niederösterreichischer Tischtennisverband (NÖTTV)",
                    "p2",
                ),
                favorites = listOf(
                    ResolvedFavorite(
                        Favorite.Player("pichler"),
                        "Katharina Habsburg-Lothringen-Esterházy",
                        "Union Tischtennisclub St. Pölten Nord-West",
                    ),
                ),
                nextFixtures = mapOf(
                    Favorite.Player("p2") to NextFixtureLineUi.Loaded(
                        HomeNextFixture(
                            previewNext.copy(opponentName = "Union Tischtennisclub St. Pölten Nord-West 1"),
                            "Union Tischtennisclub St. Pölten Nord-West 1",
                            "Union Tischtennisclub St. Pölten Nord-West",
                        ),
                    ),
                    Favorite.Player("pichler") to NextFixtureLineUi.Loaded(
                        HomeNextFixture(
                            previewNext.copy(opponentName = "Union Tischtennisclub St. Pölten Nord-West 1"),
                            "Union Tischtennisclub St. Pölten Nord-West 1",
                            "Union Tischtennisclub St. Pölten Nord-West",
                        ),
                    ),
                ),
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun HomeScreenMyClubPreview() {
    BatPreviewSurface {
        HomeScreen(
            state = loadedState.copy(selection = HomeSelectionUi.Club("Nussdorf TTC", "WTTV", "c1")),
            onAction = {},
        )
    }
}
