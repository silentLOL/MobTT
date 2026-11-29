package at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.views

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.res.stringResource
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.fixture.formatKickoff
import at.stefanirndorfer.mobtt.core.ui.share.ShareImageFrame
import at.stefanirndorfer.mobtt.core.ui.share.qrCode
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroCard
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroPillRow
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatList
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSectionHeader
import at.stefanirndorfer.mobtt.domain.club.FixtureDetail
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.formatting.formatted
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.preview.fixtureDetailNoMatchesPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.preview.fixtureDetailPlayedPreview
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.preview.fixtureDetailScheduledPreview

/**
 * A Fixture as a picture to share: the red card and every Match, in the frame every share image has (see
 * [ShareImageFrame]), with the Fixture link's [qrCode] when there is one. Callers draw it in the light theme.
 */
@Composable
fun FixtureShareImage(detail: FixtureDetail, qrCode: ImageBitmap?, modifier: Modifier = Modifier) {
    ShareImageFrame(qrCode = qrCode, modifier = modifier) { FixtureShareCard(detail) }
}

/** The part of the share image that is the Fixture's own: the red card and every Match. */
@Composable
fun ColumnScope.FixtureShareCard(detail: FixtureDetail) {
    val fixture = detail.fixture
    val status = fixture.status
    BatHeroCard(modifier = Modifier.fillMaxWidth()) {
        BatHeroPillRow(text = stringResource(R.string.fixture_detail_hero_overline))
        Text(text = fixture.homeTeamName, color = BatDesign.colors.onHero, style = BatDesign.typography.title)
        Text(text = fixture.awayTeamName, color = BatDesign.colors.onHero, style = BatDesign.typography.title)
        Text(
            text = when (status) {
                is FixtureStatus.Finished -> stringResource(R.string.fixture_detail_score, status.score.homeMatchesWon, status.score.awayMatchesWon)
                FixtureStatus.Scheduled -> stringResource(R.string.fixture_detail_not_played)
            },
            modifier = Modifier.padding(top = BatDesign.spacing.sm),
            color = BatDesign.colors.onHero,
            style = BatDesign.typography.display.copy(fontFeatureSettings = "tnum"),
        )
        Text(
            text = listOfNotNull(formatKickoff(fixture.startsAt), fixture.venue, detail.address?.formatted()).joinToString("\n"),
            color = BatDesign.colors.onHero,
            style = BatDesign.typography.body,
        )
    }
    if (status is FixtureStatus.Finished) {
        Column {
            BatSectionHeader(title = stringResource(R.string.fixture_detail_matches_title))
            if (detail.matches.isEmpty()) {
                Text(
                    text = stringResource(R.string.fixture_detail_matches_empty_body),
                    color = BatDesign.colors.textSecondary,
                    style = BatDesign.typography.body,
                )
            } else {
                BatList {
                    detail.matches.forEachIndexed { index, match -> MatchRowView(match, striped = index % 2 == 1) }
                }
            }
        }
    }
}

private const val PREVIEW_LINK = "https://links.mobtt.example/f/464821"

@BatScreenPreview
@Composable
private fun FixtureShareImageFinishedPreview() {
    BatPreviewSurface { FixtureShareImage(fixtureDetailPlayedPreview, remember { qrCode(PREVIEW_LINK, 256) }) }
}

@BatScreenPreview
@Composable
private fun FixtureShareImageScheduledPreview() {
    BatPreviewSurface { FixtureShareImage(fixtureDetailScheduledPreview, remember { qrCode(PREVIEW_LINK, 256) }) }
}

@BatScreenPreview
@Composable
private fun FixtureShareImageNoMatchesPreview() {
    BatPreviewSurface { FixtureShareImage(fixtureDetailNoMatchesPreview, remember { qrCode(PREVIEW_LINK, 256) }) }
}

@BatScreenPreview
@Composable
private fun FixtureShareImageWithoutLinkPreview() {
    BatPreviewSurface { FixtureShareImage(fixtureDetailScheduledPreview, qrCode = null) }
}

@BatScreenPreview
@Composable
private fun FixtureShareImageSixteenMatchesPreview() {
    val matches = (1..16).map { number -> fixtureDetailPlayedPreview.matches[(number - 1) % fixtureDetailPlayedPreview.matches.size].copy(number = number) }
    BatPreviewSurface { FixtureShareImage(fixtureDetailPlayedPreview.copy(matches = matches), remember { qrCode(PREVIEW_LINK, 256) }) }
}
