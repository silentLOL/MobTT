package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.views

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

private const val NAME_WIDTH = 0.6f
private const val LINEUP_ROWS = 5

/** The Team screen while it loads: the name, the League card and a lineup, shaped like the loaded screen. */
@Composable
fun TeamDetailSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BatDesign.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
        ) {
            BatSkeletonLine(widthFraction = NAME_WIDTH)
            BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.chartHeight / 2))
            BatSkeletonLine(widthFraction = 0.3f)
            Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
                repeat(LINEUP_ROWS) {
                    BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
                }
            }
        }
    }
}

@BatScreenPreview
@Composable
private fun TeamDetailSkeletonViewPreview() {
    BatPreviewSurface { TeamDetailSkeletonView(loadingLabel = "Loading Team") }
}
