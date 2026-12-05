package at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail

import android.content.Context
import androidx.browser.customtabs.CustomTabsIntent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.ObserveAsEvents
import at.stefanirndorfer.mobtt.core.ui.section.SectionStateView
import at.stefanirndorfer.mobtt.core.ui.section.SectionUi
import at.stefanirndorfer.mobtt.core.ui.share.ShareImageCapture
import at.stefanirndorfer.mobtt.core.ui.share.shareViaChooser
import at.stefanirndorfer.mobtt.designsystem.icon.BatIcon
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatCard
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatEmptyState
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatFavoriteButton
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatInfoSheet
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatInfoSheetLink
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSectionHeader
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatStatView
import at.stefanirndorfer.mobtt.domain.user.PlayerClub
import at.stefanirndorfer.mobtt.domain.user.PlayerTeams
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.formatting.ratingHistoryShare
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailAction
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailEvent
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.PlayerDetailUiState
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.preview.playerDetailLongNamesPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.preview.playerDetailNoClubPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.preview.playerDetailNoTeamsPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.preview.playerDetailPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.preview.playerDetailSectionsLoadingPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.preview.playerDetailSectionsUnavailablePreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.preview.playerDetailWithRatingHistoryPreview
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.views.ClubSectionSkeletonView
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.views.PlayerDetailSkeletonView
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.views.RatingHistorySectionView
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.views.RatingHistoryShareCard
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.views.TeamsSectionSkeletonView
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf

@Composable
fun PlayerDetailRoute(
    playerId: String,
    onOpenClub: (String) -> Unit,
    onOpenTeam: (String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: PlayerDetailViewModel = koinViewModel(
        key = playerId,
        parameters = { parametersOf(playerId) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.player_detail_rating_history_share_button_cd)
    var pendingShare by remember { mutableStateOf<PlayerDetailEvent.ShareRatingHistory?>(null) }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is PlayerDetailEvent.OpenClub -> onOpenClub(event.clubId)
            is PlayerDetailEvent.OpenTeam -> onOpenTeam(event.teamId)
            is PlayerDetailEvent.OpenWebPage -> context.openInAppBrowser(event.url)
            is PlayerDetailEvent.ShareRatingHistory -> pendingShare = event
        }
    }
    Box(modifier = modifier) {
        PlayerDetailScreen(state = uiState, onAction = viewModel::onAction)
        pendingShare?.let { event ->
            // Cleared only once shared: leaving the composition would cancel the save.
            ShareImageCapture(
                link = event.link,
                modifier = Modifier.matchParentSize(),
                onCaptured = { image ->
                    try {
                        val content = context.ratingHistoryShare(event.share, event.link)
                        context.shareViaChooser(textOnly = content, withImage = content, image = image, chooserTitle = chooserTitle)
                    } finally {
                        pendingShare = null
                    }
                },
            ) { RatingHistoryShareCard(event.share) }
        }
    }
}

@Composable
fun PlayerDetailScreen(
    state: PlayerDetailUiState,
    onAction: (PlayerDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        PlayerDetailUiState.Loading -> PlayerDetailSkeletonView(stringResource(R.string.player_detail_loading_cd), modifier)
        PlayerDetailUiState.Unavailable -> UnavailableView(modifier)
        is PlayerDetailUiState.Content -> PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(PlayerDetailAction.RefreshRequested) },
            modifier = modifier,
        ) {
            ContentView(state, onAction)
        }
    }
}

@Composable
private fun UnavailableView(modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(BatDesign.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BatEmptyState(
            icon = BatIcon.Search,
            title = stringResource(R.string.player_detail_unavailable_title),
            body = stringResource(R.string.player_detail_unavailable_body),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
    }
}

@Composable
private fun ContentView(
    state: PlayerDetailUiState.Content,
    onAction: (PlayerDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(BatDesign.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
    ) {
        HeaderView(name = state.player.name, isFavorite = state.isFavorite, onAction = onAction)
        (state.teams as? SectionUi.Loaded)?.value?.let { StatRowView(it) }
        ClubSectionView(club = state.club, onAction = onAction)
        TeamsSectionView(teams = state.teams, onAction = onAction)
        state.ratingHistory?.let { section ->
            RatingHistorySectionView(
                section = section,
                onRetry = { onAction(PlayerDetailAction.RatingHistoryRetryClicked) },
                onSpanChosen = { onAction(PlayerDetailAction.RatingHistorySpanChosen(it)) },
                onInfo = { onAction(PlayerDetailAction.RatingInfoClicked) },
                onShare = if (section.canShare) ({ onAction(PlayerDetailAction.RatingHistoryShareClicked) }) else null,
            )
        }
    }
    if (state.ratingInfoShown) {
        BatInfoSheet(
            title = stringResource(R.string.player_detail_rating_info_title),
            body = stringResource(R.string.player_detail_rating_info_body),
            closeLabel = stringResource(R.string.core_close_button_cd),
            onDismiss = { onAction(PlayerDetailAction.RatingInfoDismissed) },
            link = BatInfoSheetLink(stringResource(R.string.player_detail_rating_info_link)) { onAction(PlayerDetailAction.RatingInfoLinkClicked) },
        )
    }
}

@Composable
private fun HeaderView(
    name: String,
    isFavorite: Boolean,
    onAction: (PlayerDetailAction) -> Unit,
) {
    Row(verticalAlignment = Alignment.Top, horizontalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
        Text(
            text = name,
            modifier = Modifier
                .weight(1f)
                .semantics { heading() },
            color = BatDesign.colors.textPrimary,
            style = BatDesign.typography.display,
        )
        BatFavoriteButton(
            isFavorite = isFavorite,
            contentDescription = stringResource(
                if (isFavorite) R.string.player_detail_favorite_remove_cd else R.string.player_detail_favorite_add_cd,
                name,
            ),
            stateDescription = stringResource(
                if (isFavorite) R.string.core_favorite_on_state else R.string.core_favorite_off_state,
            ),
            onClick = { onAction(PlayerDetailAction.FavoriteClicked) },
        )
    }
}

@Composable
private fun StatRowView(teams: PlayerTeams) {
    if (teams.rcPoints == null && teams.ageGroup == null) {
        return
    }
    Row(horizontalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
        teams.rcPoints?.let { rc ->
            BatStatView(label = stringResource(R.string.player_detail_rc_label), value = rc.toString(), modifier = Modifier.weight(1f))
        }
        teams.ageGroup?.let { group ->
            BatStatView(label = stringResource(R.string.player_detail_age_group_label), value = group, modifier = Modifier.weight(1f))
        }
    }
}

/** Hidden once loaded when XTTV no longer resolves the Club. */
@Composable
private fun ClubSectionView(club: SectionUi<PlayerClub?>, onAction: (PlayerDetailAction) -> Unit) {
    if (club is SectionUi.Loaded && club.value == null) {
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
        BatSectionHeader(title = stringResource(R.string.player_detail_club_title))
        SectionStateView(
            section = club,
            loadingLabel = stringResource(R.string.player_detail_club_loading_cd),
            unavailableText = stringResource(R.string.player_detail_club_unavailable_body),
            onRetry = { onAction(PlayerDetailAction.ClubRetryClicked) },
            skeleton = { ClubSectionSkeletonView(stringResource(R.string.player_detail_club_loading_cd)) },
        ) { loaded ->
            loaded?.let {
                LinkRowView(title = it.clubName, detail = it.associationCode, onClick = { onAction(PlayerDetailAction.ClubClicked) })
            }
        }
    }
}

/** Hidden once loaded when no lineup of the Club lists the Player. */
@Composable
private fun TeamsSectionView(teams: SectionUi<PlayerTeams>, onAction: (PlayerDetailAction) -> Unit) {
    if (teams is SectionUi.Loaded && teams.value.teams.isEmpty()) {
        return
    }
    Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
        BatSectionHeader(title = stringResource(R.string.player_detail_teams_title))
        SectionStateView(
            section = teams,
            loadingLabel = stringResource(R.string.player_detail_teams_loading_cd),
            unavailableText = stringResource(R.string.player_detail_teams_unavailable_body),
            onRetry = { onAction(PlayerDetailAction.TeamsRetryClicked) },
            skeleton = { TeamsSectionSkeletonView(stringResource(R.string.player_detail_teams_loading_cd)) },
        ) { loaded ->
            Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
                loaded.teams.forEach { team ->
                    LinkRowView(title = team.name, detail = null, onClick = { onAction(PlayerDetailAction.TeamClicked(team.id)) })
                }
            }
        }
    }
}

@Composable
private fun LinkRowView(
    title: String,
    detail: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BatCard(
        modifier = modifier.fillMaxWidth(),
        onClick = onClick,
        contentPadding = PaddingValues(BatDesign.spacing.md),
    ) {
        Column(modifier = Modifier.heightIn(min = BatDesign.sizing.minTouchTarget), verticalArrangement = Arrangement.Center) {
            Text(text = title, color = BatDesign.colors.textPrimary, style = BatDesign.typography.bodyStrong)
            detail?.let {
                Text(text = it, color = BatDesign.colors.textSecondary, style = BatDesign.typography.caption)
            }
        }
    }
}

private fun Context.openInAppBrowser(url: String) = CustomTabsIntent.Builder().build().launchUrl(this, url.toUri())

@BatScreenPreview
@Composable
private fun PlayerDetailScreenLoadingPreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = PlayerDetailUiState.Loading, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenUnavailablePreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = PlayerDetailUiState.Unavailable, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenLoadedPreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailPreview, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenRefreshingPreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailPreview.copy(isRefreshing = true), onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenFavoritePreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailPreview.copy(isFavorite = true), onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenRatingHistoryPreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailWithRatingHistoryPreview, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenSectionsLoadingPreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailSectionsLoadingPreview, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenSectionsUnavailablePreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailSectionsUnavailablePreview, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenNoTeamsPreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailNoTeamsPreview, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenNoClubPreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailNoClubPreview, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun PlayerDetailScreenLongNamesPreview() {
    BatPreviewSurface {
        PlayerDetailScreen(state = playerDetailLongNamesPreview, onAction = {})
    }
}
