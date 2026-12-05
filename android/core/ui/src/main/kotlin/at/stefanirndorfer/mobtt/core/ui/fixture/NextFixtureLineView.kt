package at.stefanirndorfer.mobtt.core.ui.fixture

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.designsystem.icon.BatIcon
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatIconView
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSkeleton
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSkeletonLine
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import kotlin.time.Instant

private const val SKELETON_PAIRING_WIDTH = 0.7f
private const val SKELETON_WHEN_WIDTH = 0.5f

/**
 * The compact Next Fixture of a Home card: who plays whom, home or away, and when. A Club or Player card passes the
 * [teamName] that plays, and a Player card also the [clubName], so the line says whose Fixture it is. With an
 * [onFixtureClick] a scheduled line is its own control, at least a touch target tall, that reads as one element and
 * opens the Fixture; a free week is never a control. [onHero] draws it light on the hero card's dark background.
 */
@Composable
fun NextFixtureLineView(
    nextFixture: NextFixture,
    modifier: Modifier = Modifier,
    teamName: String? = null,
    clubName: String? = null,
    onHero: Boolean = false,
    onFixtureClick: ((fixtureId: String) -> Unit)? = null,
) {
    val colors = BatDesign.colors
    val primary = when {
        onHero -> colors.onHero
        else -> colors.textPrimary
    }
    val secondary = when {
        onHero -> colors.onHeroMuted
        else -> colors.textSecondary
    }
    val overline = overlineOf(teamName, clubName)
    when (nextFixture) {
        NextFixture.FreeWeek -> LineContent(overline, modifier, secondary) {
            Text(text = stringResource(R.string.club_free_week_title), color = primary, style = BatDesign.typography.bodyStrong)
        }
        is NextFixture.Scheduled -> {
            val pairing = pairingOf(nextFixture)
            val whenText = formatKickoff(nextFixture.fixture.startsAt)
            val description = stringResource(R.string.home_next_fixture_cd, listOfNotNull(teamName, clubName, pairing).joinToString(", "), whenText)
            val tap = if (onFixtureClick != null) {
                Modifier
                    .heightIn(min = BatDesign.sizing.minTouchTarget)
                    .clickable(role = Role.Button, onClick = { onFixtureClick(nextFixture.fixture.id) })
                    .semantics { contentDescription = description }
            } else {
                Modifier
            }
            Box(modifier = modifier.fillMaxWidth().then(tap), contentAlignment = Alignment.CenterStart) {
                LineContent(overline, Modifier.then(if (onFixtureClick != null) Modifier.clearAndSetSemantics {} else Modifier), secondary) {
                    Text(text = pairing, color = primary, style = BatDesign.typography.bodyStrong)
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm),
                    ) {
                        BatIconView(icon = BatIcon.Calendar, contentDescription = null, tint = secondary, size = BatDesign.sizing.iconSmall)
                        Text(text = whenText, color = secondary, style = BatDesign.typography.caption)
                    }
                }
            }
        }
    }
}

/** A line of a Home card that is still loading, shaped like [NextFixtureLineView]. */
@Composable
fun NextFixtureLineSkeletonView(modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = stringResource(R.string.home_next_fixture_loading_cd), modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
            BatSkeletonLine(widthFraction = SKELETON_PAIRING_WIDTH)
            BatSkeletonLine(widthFraction = SKELETON_WHEN_WIDTH)
        }
    }
}

@Composable
private fun LineContent(
    overline: String,
    modifier: Modifier,
    overlineColor: Color,
    content: @Composable () -> Unit,
) {
    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.xs)) {
        Text(text = overline.uppercase(), color = overlineColor, style = BatDesign.typography.overline)
        content()
    }
}

@Composable
private fun overlineOf(teamName: String?, clubName: String?): String = when {
    clubName != null && teamName != null -> stringResource(R.string.home_next_fixture_overline_club_team, clubName, teamName)
    clubName != null -> stringResource(R.string.home_next_fixture_overline_club, clubName)
    teamName != null -> stringResource(R.string.home_next_fixture_overline_team, teamName)
    else -> stringResource(R.string.club_next_fixture_overline)
}

@Composable
private fun pairingOf(nextFixture: NextFixture.Scheduled): String = if (nextFixture.isHome) {
    stringResource(R.string.club_fixture_home_label, nextFixture.opponentName)
} else {
    stringResource(R.string.club_fixture_away_label, nextFixture.opponentName)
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

@BatScreenPreview
@Composable
private fun NextFixtureLineCompactPreview() {
    BatPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
            NextFixtureLineView(previewNext, onFixtureClick = {})
            NextFixtureLineView(previewNext.copy(isHome = false), teamName = "TTC Olympic 1", onFixtureClick = {})
            NextFixtureLineView(previewNext, teamName = "TTC Olympic 1", clubName = "TTC Olympic", onFixtureClick = {})
        }
    }
}

@BatScreenPreview
@Composable
private fun NextFixtureLineOnHeroPreview() {
    BatPreviewSurface {
        Column(
            modifier = Modifier.background(BatDesign.colors.heroStart).fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
        ) {
            NextFixtureLineView(previewNext, teamName = "TTC Olympic 1", onHero = true, onFixtureClick = {})
            NextFixtureLineView(NextFixture.FreeWeek, onHero = true)
        }
    }
}

@BatScreenPreview
@Composable
private fun NextFixtureLineFreeWeekPreview() {
    BatPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
            NextFixtureLineView(NextFixture.FreeWeek)
            NextFixtureLineView(NextFixture.FreeWeek, clubName = "TTC Olympic")
        }
    }
}

@BatScreenPreview
@Composable
private fun NextFixtureLineLoadingPreview() {
    BatPreviewSurface { NextFixtureLineSkeletonView() }
}

@BatScreenPreview
@Composable
private fun NextFixtureLineLongNamePreview() {
    BatPreviewSurface {
        NextFixtureLineView(
            previewNext.copy(opponentName = "Union Tischtennisclub St. Pölten Nord-West 1"),
            teamName = "Union Tischtennisclub St. Pölten Nord-West 1",
            clubName = "Union Tischtennisclub St. Pölten Nord-West",
            onFixtureClick = {},
        )
    }
}
