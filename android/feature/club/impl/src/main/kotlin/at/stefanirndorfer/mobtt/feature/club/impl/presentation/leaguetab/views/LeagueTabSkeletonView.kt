package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab.views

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

/** The League tab while it finds My Player's League: the hero card and the standings, shaped like the loaded screen. */
@Composable
fun LeagueTabSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(BatDesign.spacing.lg),
            verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.lg),
        ) {
            BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.chartHeight / 2))
            BatSkeletonLine(widthFraction = 0.4f)
            Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
                repeat(STANDING_ROWS) {
                    BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
                }
            }
        }
    }
}

@BatScreenPreview
@Composable
private fun LeagueTabSkeletonViewPreview() {
    BatPreviewSurface { LeagueTabSkeletonView(loadingLabel = "Finding your League") }
}
