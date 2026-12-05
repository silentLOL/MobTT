package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import at.stefanirndorfer.mobtt.core.ui.fixture.NextFixtureLineSkeletonView
import at.stefanirndorfer.mobtt.core.ui.fixture.NextFixtureLineView
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.user.HomeNextFixture
import at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models.NextFixtureLineUi

/** The Next Fixture line below a Home card's content: a skeleton while it loads, nothing when it is hidden. */
@Composable
fun HomeNextFixtureLineView(
    line: NextFixtureLineUi,
    onFixtureClick: (String) -> Unit,
    modifier: Modifier = Modifier,
    onHero: Boolean = false,
) {
    when (line) {
        NextFixtureLineUi.Hidden -> Unit
        NextFixtureLineUi.Loading -> NextFixtureLineSkeletonView(modifier)
        is NextFixtureLineUi.Loaded -> NextFixtureLineView(
            nextFixture = line.value.next,
            modifier = modifier,
            teamName = line.value.teamName,
            clubName = line.value.clubName,
            onHero = onHero,
            onFixtureClick = onFixtureClick,
        )
    }
}

@BatScreenPreview
@Composable
private fun HomeNextFixtureLineViewPreview() {
    BatPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
            HomeNextFixtureLineView(NextFixtureLineUi.Loading, onFixtureClick = {})
            HomeNextFixtureLineView(NextFixtureLineUi.Loaded(HomeNextFixture(NextFixture.FreeWeek, null, null)), onFixtureClick = {})
            HomeNextFixtureLineView(NextFixtureLineUi.Hidden, onFixtureClick = {})
        }
    }
}
