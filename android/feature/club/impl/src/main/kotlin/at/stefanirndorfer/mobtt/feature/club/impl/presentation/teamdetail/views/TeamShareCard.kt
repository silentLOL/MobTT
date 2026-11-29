package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.fixture.NextFixtureView
import at.stefanirndorfer.mobtt.core.ui.share.ShareImageFrame
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatCard
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroCard
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroPillRow
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamShare
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.preview.teamDetailLongNamesPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.preview.teamDetailPreview

/**
 * The part of the share image that is the Team's own: a red card with its name and Club, and below it a card with the
 * League, the Team's place and its next Fixture; each part XTTV doesn't give is left out. Drawn inside a `ShareImageFrame`.
 */
@Composable
fun ColumnScope.TeamShareCard(share: TeamShare) {
    BatHeroCard(modifier = Modifier.fillMaxWidth()) {
        BatHeroPillRow(text = stringResource(R.string.team_detail_hero_overline))
        Text(text = share.teamName, color = BatDesign.colors.onHero, style = BatDesign.typography.display)
        Text(text = share.clubName, color = BatDesign.colors.onHero, style = BatDesign.typography.body)
    }
    if (share.leagueName != null || share.nextFixture != null) {
        BatCard(modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.md)) {
                if (share.leagueName != null) {
                    LeagueView(share.leagueName, share.standing)
                }
                if (share.leagueName != null && share.nextFixture != null) {
                    HorizontalDivider(color = BatDesign.colors.border)
                }
                if (share.nextFixture != null) {
                    NextFixtureView(share.nextFixture)
                }
            }
        }
    }
}

@Composable
private fun LeagueView(leagueName: String, standing: Standing?) {
    Column {
        Text(text = leagueName, color = BatDesign.colors.textPrimary, style = BatDesign.typography.title)
        if (standing != null) {
            Text(
                text = stringResource(R.string.club_team_standing_label, standing.position, standing.played, standing.points),
                color = BatDesign.colors.textSecondary,
                style = BatDesign.typography.body,
            )
        }
    }
}

private val previewShare = teamDetailPreview.let {
    TeamShare(it.team.name, it.clubName, it.league?.name, it.standing, it.nextFixture as? NextFixture.Scheduled)
}

@BatScreenPreview
@Composable
private fun TeamShareCardWithNextFixturePreview() {
    BatPreviewSurface { ShareImageFrame(qrCode = null) { TeamShareCard(previewShare) } }
}

@BatScreenPreview
@Composable
private fun TeamShareCardWithoutNextFixturePreview() {
    BatPreviewSurface { ShareImageFrame(qrCode = null) { TeamShareCard(previewShare.copy(nextFixture = null)) } }
}

@BatScreenPreview
@Composable
private fun TeamShareCardWithoutPlacePreview() {
    BatPreviewSurface { ShareImageFrame(qrCode = null) { TeamShareCard(previewShare.copy(standing = null)) } }
}

@BatScreenPreview
@Composable
private fun TeamShareCardNameOnlyPreview() {
    BatPreviewSurface { ShareImageFrame(qrCode = null) { TeamShareCard(previewShare.copy(leagueName = null, standing = null, nextFixture = null)) } }
}

@BatScreenPreview
@Composable
private fun TeamShareCardLongNamesPreview() {
    val detail = teamDetailLongNamesPreview
    val share = TeamShare(detail.team.name, detail.clubName, detail.league?.name, detail.standing, detail.nextFixture as? NextFixture.Scheduled)
    BatPreviewSurface { ShareImageFrame(qrCode = null) { TeamShareCard(share) } }
}
