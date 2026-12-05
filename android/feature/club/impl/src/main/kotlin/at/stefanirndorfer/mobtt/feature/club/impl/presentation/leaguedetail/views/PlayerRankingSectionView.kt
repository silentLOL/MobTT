package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views

import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.section.SectionMessage
import at.stefanirndorfer.mobtt.core.ui.section.SectionStateView
import at.stefanirndorfer.mobtt.core.ui.section.SectionUi
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatList
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatListRow
import at.stefanirndorfer.mobtt.domain.user.PlayerRankingRow
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.playerRankingLongNamesPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.playerRankingPreview

/**
 * The League's Player ranking page, loading on its own. Each row opens its Player; My Player's row and the rows of
 * the highlighted Team's Players are marked.
 */
@Composable
fun PlayerRankingSectionView(
    ranking: SectionUi<List<PlayerRankingRow>>,
    isMyPlayer: (playerId: String) -> Boolean,
    onPlayerClick: (playerId: String) -> Unit,
    modifier: Modifier = Modifier,
    isThisTeam: (teamId: String) -> Boolean = { false },
    teamBadge: String = "",
) {
    SectionStateView(
        section = ranking,
        loadingLabel = stringResource(R.string.league_detail_ranking_loading_cd),
        unavailableText = stringResource(R.string.league_detail_ranking_unavailable_body),
        modifier = modifier,
        skeleton = { PlayerRankingPageSkeletonView(stringResource(R.string.league_detail_ranking_loading_cd)) },
    ) { rows ->
        if (rows.isEmpty()) {
            SectionMessage(stringResource(R.string.league_detail_ranking_empty_body))
        } else {
            BatList {
                rows.forEachIndexed { index, row ->
                    RankingRow(
                        row = row,
                        isMyPlayer = isMyPlayer(row.ranked.player.id),
                        isThisTeam = isThisTeam(row.ranked.teamId),
                        teamBadge = teamBadge,
                        striped = index % 2 == 1,
                        onClick = { onPlayerClick(row.ranked.player.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun RankingRow(
    row: PlayerRankingRow,
    isMyPlayer: Boolean,
    isThisTeam: Boolean,
    teamBadge: String,
    striped: Boolean,
    onClick: () -> Unit,
) {
    val ranked = row.ranked
    val stats = stringResource(R.string.league_detail_ranking_stats_label, ranked.matchesWon, ranked.matchesLost, ranked.gamesPlayed)
    val myPlayerBadge = stringResource(R.string.league_detail_my_player_badge)
    val badge = when {
        isMyPlayer -> myPlayerBadge
        isThisTeam -> teamBadge
        else -> null
    }
    val description = listOfNotNull(
        ranked.rank?.let { stringResource(R.string.league_detail_ranking_rank_cd, it) } ?: stringResource(R.string.league_detail_ranking_unranked_cd),
        ranked.player.name,
        badge,
        row.teamName,
        stringResource(R.string.league_detail_ranking_stats_cd, ranked.matchesWon, ranked.matchesLost, ranked.gamesPlayed),
    ).joinToString(", ")
    BatListRow(
        title = ranked.player.name,
        onClick = onClick,
        leadingText = ranked.rank?.toString() ?: stringResource(R.string.league_detail_ranking_unranked_label),
        supportingText = listOfNotNull(row.teamName, stats).joinToString(" · "),
        badge = badge,
        striped = striped,
        highlighted = isMyPlayer || isThisTeam,
        contentDescription = description,
    )
}

@BatScreenPreview
@Composable
private fun PlayerRankingSectionViewPreview() {
    BatPreviewSurface {
        Column {
            PlayerRankingSectionView(
                SectionUi.Loaded(playerRankingPreview),
                isMyPlayer = { it == "gruber" },
                onPlayerClick = {},
            )
            PlayerRankingSectionView(
                SectionUi.Loaded(playerRankingLongNamesPreview),
                isMyPlayer = { false },
                onPlayerClick = {},
            )
            PlayerRankingSectionView(SectionUi.Loaded(emptyList()), isMyPlayer = { false }, onPlayerClick = {})
            PlayerRankingSectionView(SectionUi.Loading, isMyPlayer = { false }, onPlayerClick = {})
        }
    }
}
