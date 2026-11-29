package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSkeleton
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSkeletonBlock
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSkeletonLine

private const val STANDING_ROWS = 6
private const val FIXTURE_ROWS = 5
private const val RANKING_ROWS = 7

/** The League screen before the League is known: the hero card, the tab strip and the standings. */
@Composable
fun LeagueDetailSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxSize()) {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
            BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.chartHeight / 2))
            Column(
                modifier = Modifier.padding(horizontal = BatDesign.spacing.lg),
                verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm),
            ) {
                BatSkeletonLine(widthFraction = 0.6f)
                repeat(STANDING_ROWS) {
                    BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
                }
            }
        }
    }
}

/** The Fixtures page while it loads: a few Fixture cards. */
@Composable
fun FixturesPageSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
            repeat(FIXTURE_ROWS) {
                BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget * 1.5f))
            }
        }
    }
}

/** The Player ranking page while it loads: a few ranked rows. */
@Composable
fun PlayerRankingPageSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
            repeat(RANKING_ROWS) {
                BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
            }
        }
    }
}

@BatScreenPreview
@Composable
private fun LeagueDetailSkeletonViewPreview() {
    BatPreviewSurface { LeagueDetailSkeletonView(loadingLabel = "Loading League") }
}

@BatScreenPreview
@Composable
private fun LeagueDetailPageSkeletonViewsPreview() {
    BatPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
            FixturesPageSkeletonView(loadingLabel = "Loading Fixtures")
            PlayerRankingPageSkeletonView(loadingLabel = "Loading Player ranking")
        }
    }
}
