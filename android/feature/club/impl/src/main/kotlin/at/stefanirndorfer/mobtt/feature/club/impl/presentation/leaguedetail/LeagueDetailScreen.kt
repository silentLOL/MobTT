package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.ObserveAsEvents
import at.stefanirndorfer.mobtt.core.ui.section.SectionMessage
import at.stefanirndorfer.mobtt.core.ui.section.SectionStateView
import at.stefanirndorfer.mobtt.core.ui.section.SectionUi
import at.stefanirndorfer.mobtt.core.ui.share.ShareImageCapture
import at.stefanirndorfer.mobtt.core.ui.share.shareViaChooser
import at.stefanirndorfer.mobtt.designsystem.icon.BatIcon
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatEmptyState
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroCard
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroPillRow
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatIconButton
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatList
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatListRow
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatPrimaryButton
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSegmentedControl
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatTabRow
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.formatting.leagueTableShare
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailTab
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueDetailUiState
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueFixtureList
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.leagueDetailEmptyPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.leagueDetailLongNamesPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.leagueDetailPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.leagueFixturesLongNamesPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.leagueFixturesPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.playerRankingLongNamesPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.playerRankingPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views.FixtureRowView
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views.FixturesPageSkeletonView
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views.LeagueDetailSkeletonView
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views.LeagueTableShareCard
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views.PlayerRankingSectionView
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views.TeamFixturesToggleView
import org.koin.androidx.compose.koinViewModel
import org.koin.core.parameter.parametersOf
import kotlin.math.roundToInt

@Composable
fun LeagueDetailRoute(
    leagueId: String,
    highlightTeamId: String?,
    openedFromTeamId: String?,
    onOpenTeam: (String) -> Unit,
    onOpenFixture: (String) -> Unit,
    onOpenPlayer: (String) -> Unit,
    modifier: Modifier = Modifier,
    reportsScreenView: Boolean = true,
    viewModel: LeagueDetailViewModel = koinViewModel(
        key = "$leagueId/$highlightTeamId/$openedFromTeamId",
        parameters = { parametersOf(leagueId, highlightTeamId, openedFromTeamId, reportsScreenView) },
    ),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val chooserTitle = stringResource(R.string.league_detail_table_share_button_cd)
    var pendingShare by remember { mutableStateOf<LeagueDetailEvent.ShareLeagueTable?>(null) }
    ObserveAsEvents(viewModel.events) { event ->
        when (event) {
            is LeagueDetailEvent.OpenTeam -> onOpenTeam(event.teamId)
            is LeagueDetailEvent.OpenFixture -> onOpenFixture(event.fixtureId)
            is LeagueDetailEvent.OpenPlayer -> onOpenPlayer(event.playerId)
            is LeagueDetailEvent.ShareLeagueTable -> pendingShare = event
        }
    }
    Box(modifier = modifier) {
        LeagueDetailScreen(state = uiState, onAction = viewModel::onAction)
        pendingShare?.let { event ->
            // Cleared only once shared: leaving the composition would cancel the save.
            ShareImageCapture(
                link = event.link,
                modifier = Modifier.matchParentSize(),
                onCaptured = { image ->
                    try {
                        val content = context.leagueTableShare(event.share, event.link)
                        context.shareViaChooser(textOnly = content, withImage = content, image = image, chooserTitle = chooserTitle)
                    } finally {
                        pendingShare = null
                    }
                },
            ) { LeagueTableShareCard(event.share) }
        }
    }
}

@Composable
fun LeagueDetailScreen(
    state: LeagueDetailUiState,
    onAction: (LeagueDetailAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        LeagueDetailUiState.Loading -> LeagueDetailSkeletonView(stringResource(R.string.league_detail_loading_cd), modifier)
        LeagueDetailUiState.Error -> ErrorView(onRetry = { onAction(LeagueDetailAction.RetryClicked) }, modifier = modifier)
        is LeagueDetailUiState.Content -> PullToRefreshBox(
            isRefreshing = state.isRefreshing,
            onRefresh = { onAction(LeagueDetailAction.RefreshRequested) },
            modifier = modifier,
        ) {
            ContentView(state, onAction)
        }
    }
}

@Composable
private fun ErrorView(onRetry: () -> Unit, modifier: Modifier = Modifier) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(BatDesign.spacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        BatEmptyState(
            icon = BatIcon.Club,
            title = stringResource(R.string.league_detail_error_title),
            body = stringResource(R.string.league_detail_error_body),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        )
        BatPrimaryButton(text = stringResource(R.string.league_detail_error_retry_button), onClick = onRetry)
    }
}

@Composable
private fun ContentView(state: LeagueDetailUiState.Content, onAction: (LeagueDetailAction) -> Unit, modifier: Modifier = Modifier) {
    val detail = state.detail
    val highlightIsMyTeam = state.highlightIsMyTeam
    val highlightBadge = stringResource(
        if (highlightIsMyTeam) {
            R.string.league_detail_my_team_badge
        } else {
            R.string.team_detail_this_team_badge
        },
    )
    val highlightRowDescription = if (highlightIsMyTeam) {
        R.string.league_detail_standing_row_my_team_cd
    } else {
        R.string.team_detail_standing_row_this_team_cd
    }
    val onlyTeamFixturesLabel = stringResource(
        if (highlightIsMyTeam) {
            R.string.league_detail_only_my_team_fixtures_label
        } else {
            R.string.league_detail_only_team_fixtures_label
        },
    )
    val tabs = LeagueDetailTab.entries
    val pagerState = rememberPagerState(initialPage = state.selectedTab.ordinal) { tabs.size }
    LaunchedEffect(state.selectedTab) {
        if (pagerState.currentPage != state.selectedTab.ordinal) {
            pagerState.animateScrollToPage(state.selectedTab.ordinal)
        }
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.settledPage }.collect { onAction(LeagueDetailAction.TabSelected(tabs[it])) }
    }
    val header = remember { CollapsingHeaderState() }
    Column(modifier = modifier.fillMaxSize().nestedScroll(header.connection)) {
        Box(modifier = Modifier.collapsing(header)) {
            BatHeroCard(modifier = Modifier.fillMaxWidth().padding(BatDesign.spacing.lg)) {
                Column(
                    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) {},
                    verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm),
                ) {
                    BatHeroPillRow(
                        text = stringResource(R.string.league_detail_hero_overline),
                        trailing = if (state.canShare && state.selectedTab == LeagueDetailTab.Standings) {
                            {
                                BatIconButton(
                                    icon = BatIcon.Share,
                                    contentDescription = stringResource(R.string.league_detail_table_share_button_cd),
                                    onClick = { onAction(LeagueDetailAction.ShareClicked) },
                                )
                            }
                        } else {
                            null
                        },
                    )
                    Text(text = detail.league.name, color = BatDesign.colors.onHero, style = BatDesign.typography.display)
                }
            }
        }
        BatTabRow(
            tabs = listOf(
                stringResource(R.string.league_detail_fixtures_title),
                stringResource(R.string.league_detail_standing_title),
                stringResource(R.string.league_detail_ranking_title),
            ),
            selectedIndex = state.selectedTab.ordinal,
            onSelect = { onAction(LeagueDetailAction.TabSelected(tabs[it])) },
        )
        HorizontalPager(state = pagerState, modifier = Modifier.weight(1f).fillMaxWidth()) { page ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(BatDesign.spacing.lg),
            ) {
                when (tabs[page]) {
                    LeagueDetailTab.Standings -> StandingsPage(state, highlightBadge, highlightRowDescription, onAction)
                    LeagueDetailTab.Fixtures -> FixturesPage(state, onlyTeamFixturesLabel, highlightBadge, onAction)
                    LeagueDetailTab.Ranking -> PlayerRankingSectionView(
                        ranking = state.ranking,
                        isMyPlayer = state::isMyPlayer,
                        onPlayerClick = { onAction(LeagueDetailAction.PlayerClicked(it)) },
                        isThisTeam = state::isThisTeam,
                        teamBadge = highlightBadge,
                    )
                }
            }
        }
    }
}

@Composable
private fun StandingsPage(
    state: LeagueDetailUiState.Content,
    highlightBadge: String,
    @StringRes highlightRowDescription: Int,
    onAction: (LeagueDetailAction) -> Unit,
) {
    val standings = state.detail.standings
    if (standings.isEmpty()) {
        SectionMessage(stringResource(R.string.league_detail_standing_empty_body))
    } else {
        BatList {
            standings.forEachIndexed { index, standing ->
                val isThisTeam = state.isThisTeam(standing.teamId)
                BatListRow(
                    title = standing.teamName,
                    onClick = if (state.opensTeam(standing.teamId)) {
                        { onAction(LeagueDetailAction.TeamClicked(standing.teamId)) }
                    } else {
                        null
                    },
                    leadingText = standing.position.toString(),
                    supportingText = stringResource(R.string.team_detail_standing_stats_label, standing.played, standing.points),
                    badge = if (isThisTeam) highlightBadge else null,
                    striped = index % 2 == 1,
                    highlighted = isThisTeam,
                    contentDescription = stringResource(
                        if (isThisTeam) highlightRowDescription else R.string.team_detail_standing_row_cd,
                        standing.position,
                        standing.teamName,
                        standing.played,
                        standing.points,
                    ),
                )
            }
        }
    }
}

@Composable
private fun FixturesPage(
    state: LeagueDetailUiState.Content,
    onlyTeamFixturesLabel: String,
    highlightBadge: String,
    onAction: (LeagueDetailAction) -> Unit,
) {
    SectionStateView(
        section = state.fixtures,
        loadingLabel = stringResource(R.string.league_detail_fixtures_loading_cd),
        unavailableText = stringResource(R.string.league_detail_fixtures_unavailable_body),
        skeleton = { FixturesPageSkeletonView(stringResource(R.string.league_detail_fixtures_loading_cd)) },
    ) {
        if (!state.hasFixtures) {
            SectionMessage(stringResource(R.string.league_detail_fixtures_empty_body))
            return@SectionStateView
        }
        val lists = LeagueFixtureList.entries
        BatSegmentedControl(
            options = listOf(
                stringResource(R.string.league_detail_fixtures_upcoming_label),
                stringResource(R.string.league_detail_fixtures_played_label),
            ),
            selectedIndex = state.shownFixtureList.ordinal,
            onSelect = { onAction(LeagueDetailAction.FixtureListSelected(lists[it])) },
            modifier = Modifier.padding(bottom = BatDesign.spacing.sm),
        )
        if (state.highlightTeamId != null) {
            TeamFixturesToggleView(
                label = onlyTeamFixturesLabel,
                checked = state.onlyTeamFixtures,
                onCheckedChange = { onAction(LeagueDetailAction.OnlyTeamFixturesToggled(it)) },
            )
        }
        val fixtures = state.visibleFixtures
        if (fixtures.isEmpty()) {
            SectionMessage(
                stringResource(
                    when (state.shownFixtureList) {
                        LeagueFixtureList.Upcoming -> R.string.league_detail_fixtures_upcoming_empty_body
                        LeagueFixtureList.Played -> R.string.league_detail_fixtures_played_empty_body
                    },
                ),
            )
        } else {
            BatList {
                fixtures.forEachIndexed { index, fixture ->
                    FixtureRowView(
                        fixture = fixture,
                        isThisTeam = state.isTeamFixture(fixture) && !state.onlyTeamFixtures,
                        highlightBadge = highlightBadge,
                        striped = index % 2 == 1,
                        onClick = { onAction(LeagueDetailAction.FixtureInfoClicked(fixture.id)) },
                    )
                }
            }
        }
    }
}

/**
 * Shrinks the hero card as the page below scrolls up and brings it back when the page is at its top, so the tabs stay
 * on screen while the content scrolls.
 */
private class CollapsingHeaderState {
    var heightPx = 0
    var offsetPx by mutableFloatStateOf(0f)

    val connection = object : NestedScrollConnection {
        override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset = if (available.y < 0f) {
            Offset(0f, move(available.y))
        } else {
            Offset.Zero
        }

        override fun onPostScroll(consumed: Offset, available: Offset, source: NestedScrollSource): Offset = if (available.y > 0f) {
            Offset(0f, move(available.y))
        } else {
            Offset.Zero
        }
    }

    private fun move(delta: Float): Float {
        val next = (offsetPx + delta).coerceIn(-heightPx.toFloat(), 0f)
        val used = next - offsetPx
        offsetPx = next
        return used
    }
}

private fun Modifier.collapsing(header: CollapsingHeaderState): Modifier = clipToBounds().layout { measurable, constraints ->
    val placeable = measurable.measure(constraints)
    header.heightPx = placeable.height
    val visible = (placeable.height + header.offsetPx.roundToInt()).coerceAtLeast(0)
    layout(placeable.width, visible) { placeable.place(0, header.offsetPx.roundToInt()) }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenLoadingPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(state = LeagueDetailUiState.Loading, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenErrorPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(state = LeagueDetailUiState.Error, onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenLoadedPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailPreview,
                fixtures = SectionUi.Loaded(leagueFixturesPreview),
                selectedTab = LeagueDetailTab.Fixtures,
                ranking = SectionUi.Loaded(playerRankingPreview),
                myPlayerId = "gruber",
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenRefreshingPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(state = LeagueDetailUiState.Content(leagueDetailPreview, isRefreshing = true), onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenStandingsPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(state = LeagueDetailUiState.Content(leagueDetailPreview), onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenRankingPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailPreview,
                ranking = SectionUi.Loaded(playerRankingPreview),
                selectedTab = LeagueDetailTab.Ranking,
                myPlayerId = "gruber",
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenPlayedFixturesPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailPreview,
                fixtures = SectionUi.Loaded(leagueFixturesPreview),
                selectedTab = LeagueDetailTab.Fixtures,
                chosenFixtureList = LeagueFixtureList.Played,
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenNoUpcomingFixturesPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailPreview,
                fixtures = SectionUi.Loaded(leagueFixturesPreview.filter { it.status is FixtureStatus.Finished }),
                selectedTab = LeagueDetailTab.Fixtures,
                chosenFixtureList = LeagueFixtureList.Upcoming,
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenNoPlayedFixturesPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailPreview,
                fixtures = SectionUi.Loaded(leagueFixturesPreview.filter { it.status !is FixtureStatus.Finished }),
                selectedTab = LeagueDetailTab.Fixtures,
                chosenFixtureList = LeagueFixtureList.Played,
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenFixturesLoadingPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(leagueDetailPreview, selectedTab = LeagueDetailTab.Fixtures),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenHighlightedPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailPreview,
                highlightTeamId = "olympic-1",
                fixtures = SectionUi.Loaded(leagueFixturesPreview),
                selectedTab = LeagueDetailTab.Fixtures,
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenMyTeamPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailPreview,
                highlightTeamId = "olympic-1",
                openedFromTeamId = null,
                fixtures = SectionUi.Loaded(leagueFixturesPreview),
                selectedTab = LeagueDetailTab.Fixtures,
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenOnlyTeamFixturesPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailPreview,
                highlightTeamId = "olympic-1",
                onlyTeamFixtures = true,
                fixtures = SectionUi.Loaded(leagueFixturesPreview),
                selectedTab = LeagueDetailTab.Fixtures,
            ),
            onAction = {},
        )
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenEmptyPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(state = LeagueDetailUiState.Content(leagueDetailEmptyPreview), onAction = {})
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailScreenLongNamesPreview() {
    BatPreviewSurface {
        LeagueDetailScreen(
            state = LeagueDetailUiState.Content(
                leagueDetailLongNamesPreview,
                fixtures = SectionUi.Loaded(leagueFixturesLongNamesPreview),
                ranking = SectionUi.Loaded(playerRankingLongNamesPreview),
                selectedTab = LeagueDetailTab.Ranking,
            ),
            onAction = {},
        )
    }
}
