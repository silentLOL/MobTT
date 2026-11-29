package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.stringResource
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.share.ShareImageFrame
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroCard
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroPillRow
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatList
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatListRow
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.formatting.dayLabel
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueTableShare
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.preview.leagueDetailPreview
import kotlinx.datetime.LocalDate

/**
 * The part of the share image that is the League table's own: a red card with the League and the day the table was drawn,
 * and every Team's row as the screen shows it, the marked Team's row highlighted. Drawn inside a `ShareImageFrame`.
 */
@Composable
fun ColumnScope.LeagueTableShareCard(share: LeagueTableShare) {
    BatHeroCard(modifier = Modifier.fillMaxWidth()) {
        BatHeroPillRow(text = stringResource(R.string.league_detail_standing_title))
        Text(text = share.leagueName, color = BatDesign.colors.onHero, style = BatDesign.typography.title)
        Text(
            text = stringResource(R.string.league_detail_table_share_as_of, dayLabel(share.drawnOn, LocalConfiguration.current.locales[0])),
            color = BatDesign.colors.onHero,
            style = BatDesign.typography.body,
        )
    }
    val badge = stringResource(
        if (share.highlightIsMyTeam) {
            R.string.league_detail_my_team_badge
        } else {
            R.string.team_detail_this_team_badge
        },
    )
    BatList {
        share.standings.forEachIndexed { index, standing ->
            val marked = standing.teamId == share.highlightTeamId
            BatListRow(
                title = standing.teamName,
                leadingText = standing.position.toString(),
                supportingText = stringResource(R.string.team_detail_standing_stats_label, standing.played, standing.points),
                badge = if (marked) badge else null,
                striped = index % 2 == 1,
                highlighted = marked,
            )
        }
    }
}

private val previewShare = LeagueTableShare(
    leagueName = leagueDetailPreview.league.name,
    standings = leagueDetailPreview.standings,
    highlightTeamId = "olympic-1",
    highlightIsMyTeam = false,
    drawnOn = LocalDate(2026, 11, 29),
)

@BatScreenPreview
@Composable
private fun LeagueTableShareCardSmallPreview() {
    BatPreviewSurface { ShareImageFrame(qrCode = null) { LeagueTableShareCard(previewShare.copy(highlightTeamId = null)) } }
}

@BatScreenPreview
@Composable
private fun LeagueTableShareCardMarkedTeamPreview() {
    BatPreviewSurface { ShareImageFrame(qrCode = null) { LeagueTableShareCard(previewShare.copy(highlightIsMyTeam = true)) } }
}

@BatScreenPreview
@Composable
private fun LeagueTableShareCardLargePreview() {
    val large = List(LARGE_TABLE_TEAMS) { index -> Standing(index + 1, "team-$index", "Team ${index + 1} mit einem langen Namen", played = 22, points = 44 - index * 2) }
    BatPreviewSurface { ShareImageFrame(qrCode = null) { LeagueTableShareCard(previewShare.copy(standings = large, highlightTeamId = "team-3")) } }
}

private const val LARGE_TABLE_TEAMS = 14
