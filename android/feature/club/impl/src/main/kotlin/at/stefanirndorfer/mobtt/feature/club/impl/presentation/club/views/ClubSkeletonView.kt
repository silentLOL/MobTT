package at.stefanirndorfer.mobtt.feature.club.impl.presentation.club.views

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

private const val SECTION_TITLE_WIDTH = 0.3f
private const val TEAM_ROWS = 3

/** The Club screen while it loads: the hero card, the Teams title and a few Team rows, shaped like the loaded screen. */
@Composable
fun ClubSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BatDesign.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
        ) {
            BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.chartHeight / 2))
            BatSkeletonLine(widthFraction = SECTION_TITLE_WIDTH)
            Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
                repeat(TEAM_ROWS) {
                    BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
                }
            }
        }
    }
}

@BatScreenPreview
@Composable
private fun ClubSkeletonViewPreview() {
    BatPreviewSurface { ClubSkeletonView(loadingLabel = "Loading Club") }
}
