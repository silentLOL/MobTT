package at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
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

/** The Player screen before the Player is known: the name, the stat row and one section, shaped like the loaded screen. */
@Composable
fun PlayerDetailSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BatDesign.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
        ) {
            BatSkeletonBlock(Modifier.fillMaxWidth(NAME_WIDTH).height(BatDesign.sizing.iconButton))
            Row(horizontalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
                BatSkeletonBlock(Modifier.weight(1f).height(BatDesign.sizing.minTouchTarget * STAT_HEIGHT_ROWS))
                BatSkeletonBlock(Modifier.weight(1f).height(BatDesign.sizing.minTouchTarget * STAT_HEIGHT_ROWS))
            }
            BatSkeletonLine(widthFraction = SECTION_TITLE_WIDTH)
            BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
        }
    }
}

/** The Club row, while the Club section loads. */
@Composable
fun ClubSectionSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxWidth()) {
        BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
    }
}

/** Two Team rows, while the Teams section loads. */
@Composable
fun TeamsSectionSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
            BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
            BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
        }
    }
}

/** The chart, while the Rating history loads. */
@Composable
fun RatingHistorySkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxWidth()) {
        BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.chartHeight))
    }
}

private const val NAME_WIDTH = 0.6f
private const val SECTION_TITLE_WIDTH = 0.3f
private const val STAT_HEIGHT_ROWS = 1.5f

@BatScreenPreview
@Composable
private fun PlayerDetailSkeletonViewPreview() {
    BatPreviewSurface { PlayerDetailSkeletonView(loadingLabel = "Loading") }
}

@BatScreenPreview
@Composable
private fun PlayerDetailSectionSkeletonViewsPreview() {
    BatPreviewSurface {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg)) {
            ClubSectionSkeletonView(loadingLabel = "Loading")
            TeamsSectionSkeletonView(loadingLabel = "Loading")
            RatingHistorySkeletonView(loadingLabel = "Loading")
        }
    }
}
