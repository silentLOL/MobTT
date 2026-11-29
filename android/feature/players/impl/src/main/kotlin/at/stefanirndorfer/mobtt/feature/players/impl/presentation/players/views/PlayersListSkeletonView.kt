package at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.views

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSkeleton
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSkeletonBlock

private const val ROW_COUNT = 6

/** The search field and a few Player rows, while the Club's Players load. */
@Composable
fun PlayersListSkeletonView(loadingLabel: String, modifier: Modifier = Modifier) {
    BatSkeleton(loadingLabel = loadingLabel, modifier = modifier.fillMaxWidth()) {
        Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm)) {
            BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
            repeat(ROW_COUNT) {
                BatSkeletonBlock(Modifier.fillMaxWidth().height(BatDesign.sizing.minTouchTarget))
            }
        }
    }
}

@BatScreenPreview
@Composable
private fun PlayersListSkeletonViewPreview() {
    BatPreviewSurface { PlayersListSkeletonView(loadingLabel = "Loading") }
}
