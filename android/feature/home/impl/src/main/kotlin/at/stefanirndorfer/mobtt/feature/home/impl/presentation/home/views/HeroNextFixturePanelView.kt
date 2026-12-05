package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.views

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.CornerSize
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.fixture.NextFixtureLineSkeletonView
import at.stefanirndorfer.mobtt.core.ui.fixture.NextFixtureView
import at.stefanirndorfer.mobtt.core.ui.fixture.formatKickoff
import at.stefanirndorfer.mobtt.core.ui.fixture.pairingOf
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroCard
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.user.HomeNextFixture
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.NextFixtureLineUi
import kotlin.time.Instant

/**
 * The Next Fixture panel directly beneath the hero card: the Team detail's [NextFixtureView] on a surface card, with the
 * bottom corners rounded so it and the hero (see `BatHeroCard(attachedBelow = true)`) read as one card. A Club or Player
 * hero names the Team (and Club) the Fixture belongs to in a caption above it. A scheduled Fixture makes the whole panel
 * one button that opens the Fixture; a free week is plain text. Nothing is drawn while the line is hidden.
 */
@Composable
fun HeroNextFixturePanelView(
    line: NextFixtureLineUi,
    onFixtureClick: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    if (line == NextFixtureLineUi.Hidden) {
        return
    }
    val shape = BatDesign.shapes.extraLarge.copy(topStart = CornerSize(0), topEnd = CornerSize(0))
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = BatDesign.colors.surface,
        contentColor = BatDesign.colors.textPrimary,
        border = BorderStroke(BatDesign.sizing.borderThin, BatDesign.colors.border),
    ) {
        when (line) {
            NextFixtureLineUi.Hidden -> Unit
            NextFixtureLineUi.Loading -> NextFixtureLineSkeletonView(modifier = Modifier.padding(BatDesign.spacing.lg))
            is NextFixtureLineUi.Loaded -> LoadedPanel(line.value, onFixtureClick)
        }
    }
}

@Composable
private fun LoadedPanel(value: HomeNextFixture, onFixtureClick: (String) -> Unit) {
    val next = value.next
    val context = listOfNotNull(
        value.clubName?.let { stringResource(R.string.home_next_fixture_context_club, it) },
        value.teamName?.let { stringResource(R.string.home_next_fixture_context_team, it) },
    ).takeIf { it.isNotEmpty() }?.joinToString(" · ")
    val tap = when (next) {
        NextFixture.FreeWeek -> Modifier
        is NextFixture.Scheduled -> {
            val description = stringResource(
                R.string.home_next_fixture_cd,
                listOfNotNull(value.teamName, value.clubName, pairingOf(next)).joinToString(", "),
                formatKickoff(next.fixture.startsAt),
            )
            Modifier
                .heightIn(min = BatDesign.sizing.minTouchTarget)
                .clickable(role = Role.Button, onClick = { onFixtureClick(next.fixture.id) })
                .semantics { contentDescription = description }
        }
    }
    val isControl = next is NextFixture.Scheduled
    // As a control the panel reads as one element; the children must not add their own.
    val inner = when {
        isControl -> Modifier.clearAndSetSemantics {}
        else -> Modifier
    }
    Column(
        modifier = Modifier.fillMaxWidth().then(tap).padding(BatDesign.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.xs),
    ) {
        context?.let { Text(text = it, modifier = inner, color = BatDesign.colors.textSecondary, style = BatDesign.typography.caption) }
        NextFixtureView(next, modifier = inner)
    }
}

private val previewFixture = Fixture(
    id = "f",
    homeTeamId = "t1",
    homeTeamName = "TTC Olympic 1",
    awayTeamId = "t2",
    awayTeamName = "SK VÖEST Wien 1",
    startsAt = Instant.fromEpochSeconds(1_800_000_000),
    venue = "Sporthalle Olympic",
    status = FixtureStatus.Scheduled,
)

private val previewNext = NextFixture.Scheduled(previewFixture, "SK VÖEST Wien 1", isHome = true)

@Composable
private fun HeroWithPanel(line: NextFixtureLineUi) {
    Column {
        BatHeroCard(modifier = Modifier.fillMaxWidth(), attachedBelow = line != NextFixtureLineUi.Hidden) {
            Text(text = "Nussdorf TTC", color = BatDesign.colors.onHero, style = BatDesign.typography.display)
        }
        HeroNextFixturePanelView(line, onFixtureClick = {})
    }
}

@BatScreenPreview
@Composable
private fun HeroNextFixturePanelViewPreview() {
    BatPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
            HeroWithPanel(NextFixtureLineUi.Loaded(HomeNextFixture(previewNext, null, null)))
            HeroWithPanel(NextFixtureLineUi.Loaded(HomeNextFixture(previewNext.copy(isHome = false), "TTC Olympic 1", null)))
            HeroWithPanel(NextFixtureLineUi.Loaded(HomeNextFixture(previewNext, "TTC Olympic 1", "TTC Olympic")))
            HeroWithPanel(NextFixtureLineUi.Loaded(HomeNextFixture(NextFixture.FreeWeek, null, null)))
            HeroWithPanel(NextFixtureLineUi.Loading)
            HeroWithPanel(NextFixtureLineUi.Hidden)
        }
    }
}

@BatScreenPreview
@Composable
private fun HeroNextFixturePanelViewLongNamePreview() {
    BatPreviewSurface {
        HeroWithPanel(
            NextFixtureLineUi.Loaded(
                HomeNextFixture(
                    previewNext.copy(opponentName = "Union Tischtennisclub St. Pölten Nord-West 1"),
                    "Union Tischtennisclub St. Pölten Nord-West 1",
                    "Union Tischtennisclub St. Pölten Nord-West",
                ),
            ),
        )
    }
}
