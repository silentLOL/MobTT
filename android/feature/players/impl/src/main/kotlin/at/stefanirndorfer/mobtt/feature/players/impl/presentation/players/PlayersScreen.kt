package at.stefanirndorfer.mobtt.feature.players.impl.presentation.players

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.pulltorefresh.PullToRefreshDefaults
import androidx.compose.material3.pulltorefresh.pullToRefresh
import androidx.compose.material3.pulltorefresh.rememberPullToRefreshState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsSource
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.ObserveAsEvents
import at.stefanirndorfer.mobtt.core.ui.directory.AssociationClubRows
import at.stefanirndorfer.mobtt.core.ui.directory.AssociationClubSheet
import at.stefanirndorfer.mobtt.core.ui.directory.DirectoryPickerView
import at.stefanirndorfer.mobtt.core.ui.directory.models.AssociationClubUi
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryEntryUi
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectorySectionUi
import at.stefanirndorfer.mobtt.designsystem.icon.BatIcon
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatEmptyState
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSecondaryButton
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayerEntryUi
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersAction
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersEvent
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersListUi
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersMode
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersUiState
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.preview.playersLoadedPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.preview.playersLoadingPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.preview.playersNoAssociationPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.preview.playersNoClubPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.preview.playersNoMatchesPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.preview.playersUnavailablePreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.views.PlayersListSkeletonView
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PlayersRoute(
    onOpenPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
    mode: PlayersMode = PlayersMode.Browse,
    source: String = AnalyticsSource.HOME,
    onChosen: () -> Unit = {},
    viewModel: PlayersViewModel = koinViewModel(
        key = "${mode.name}-$source",
        parameters = { parametersOf(mode, source) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is PlayersEvent.OpenPlayer -> onOpenPlayer(event.playerId)
            PlayersEvent.Chosen -> onChosen()
        }
    }
    PlayersScreen(state = uiState, onAction = viewModel::onAction, modifier = modifier)
}

@Composable
fun PlayersScreen(
    state: PlayersUiState,
    onAction: (PlayersAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val pullState = rememberPullToRefreshState()
    // Only a loaded list can be pulled: the pull is switched off, not the box swapped, so the typed name and scroll position stay.
    Box(
        modifier = modifier.pullToRefresh(
            isRefreshing = state.isRefreshing,
            state = pullState,
            enabled = state.list is PlayersListUi.Loaded,
            onRefresh = { onAction(PlayersAction.RefreshRequested) },
        ),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(BatDesign.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
        ) {
            AssociationClubRows(
                state = AssociationClubUi(state.association, state.club),
                onAssociationClick = { onAction(PlayersAction.AssociationRowClicked) },
                onClubClick = { onAction(PlayersAction.ClubRowClicked) },
            )
            PlayersList(state, onAction)
        }
        PullToRefreshDefaults.Indicator(
            state = pullState,
            isRefreshing = state.isRefreshing,
            modifier = Modifier.align(Alignment.TopCenter),
        )
    }
    state.picker?.let {
        AssociationClubSheet(
            sheet = it,
            onQueryChange = { query -> onAction(PlayersAction.PickerQueryChanged(query)) },
            onEntryClick = { id -> onAction(PlayersAction.PickerEntryClicked(id)) },
            onDismiss = { onAction(PlayersAction.PickerDismissed) },
        )
    }
}

@Composable
private fun PlayersList(state: PlayersUiState, onAction: (PlayersAction) -> Unit) {
    when (val list = state.list) {
        PlayersListUi.PickClub -> BatEmptyState(
            icon = BatIcon.Search,
            title = stringResource(R.string.core_tab_players_label),
            body = stringResource(R.string.players_pick_club_body),
        )
        PlayersListUi.Loading -> PlayersListSkeletonView(stringResource(R.string.players_list_loading_cd))
        PlayersListUi.Unavailable -> Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.md),
        ) {
            BatEmptyState(
                icon = BatIcon.Search,
                title = stringResource(R.string.players_unavailable_title),
                body = stringResource(R.string.players_unavailable_body),
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
            BatSecondaryButton(
                text = stringResource(R.string.players_retry_button),
                onClick = { onAction(PlayersAction.RetryClicked) },
            )
        }
        PlayersListUi.NoTeams -> BatEmptyState(
            icon = BatIcon.Search,
            title = stringResource(R.string.players_no_teams_title),
            body = stringResource(R.string.players_no_teams_body),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        is PlayersListUi.Loaded -> DirectoryPickerView(
            query = state.query,
            onQueryChange = { onAction(PlayersAction.QueryChanged(it)) },
            sections = listOf(DirectorySectionUi(title = null, entries = list.entries.map { it.toDirectoryEntry() })),
            onEntryClick = { _, entry -> onAction(PlayersAction.PlayerClicked(entry.id)) },
            entryRole = Role.Button,
            searchPlaceholder = stringResource(R.string.players_search_placeholder),
        )
    }
}

@Composable
private fun PlayerEntryUi.toDirectoryEntry() = DirectoryEntryUi(
    id = id,
    title = name,
    subtitle = rcPoints?.let { stringResource(R.string.team_detail_lineup_rc_label, it) },
    selected = false,
)

@BatScreenPreview
@Composable
private fun PlayersScreenNoAssociationPreview() {
    BatPreviewSurface { PlayersScreen(playersNoAssociationPreview, {}) }
}

@BatScreenPreview
@Composable
private fun PlayersScreenNoClubPreview() {
    BatPreviewSurface { PlayersScreen(playersNoClubPreview, {}) }
}

@BatScreenPreview
@Composable
private fun PlayersScreenLoadedPreview() {
    BatPreviewSurface { PlayersScreen(playersLoadedPreview, {}) }
}

@BatScreenPreview
@Composable
private fun PlayersScreenRefreshingPreview() {
    BatPreviewSurface { PlayersScreen(playersLoadedPreview.copy(isRefreshing = true), {}) }
}

@BatScreenPreview
@Composable
private fun PlayersScreenNoMatchesPreview() {
    BatPreviewSurface { PlayersScreen(playersNoMatchesPreview, {}) }
}

@BatScreenPreview
@Composable
private fun PlayersScreenLoadingPreview() {
    BatPreviewSurface { PlayersScreen(playersLoadingPreview, {}) }
}

@BatScreenPreview
@Composable
private fun PlayersScreenUnavailablePreview() {
    BatPreviewSurface { PlayersScreen(playersUnavailablePreview, {}) }
}
