package at.stefanirndorfer.mobtt.designsystem.ui.components

import android.provider.Settings
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.State
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.unit.Dp
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign

private const val SHIMMER_MILLIS = 1_200
private const val SHIMMER_HIGHLIGHT_ALPHA = 0.6f
private const val DEFAULT_LINE_FRACTION = 1f

/** How far the shimmer has travelled across its blocks, 0 to 1, or null when it is not moving (no [BatSkeleton] around, or animations off). */
private val LocalSkeletonProgress = compositionLocalOf<State<Float>?> { null }

/**
 * The placeholder for something that is loading: put [BatSkeletonLine], [BatSkeletonBlock] and [BatSkeletonCircle] in
 * [content], shaped like what will replace them. All of them shimmer in step. A screen reader finds one element,
 * [loadingLabel], and none of the shapes inside. With animations turned off (a zero animator duration scale) the
 * shapes stay still.
 */
@Composable
fun BatSkeleton(
    loadingLabel: String,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    val progress: State<Float>? = if (animationsEnabled()) {
        rememberInfiniteTransition(label = "skeleton").animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(SHIMMER_MILLIS, easing = LinearEasing), RepeatMode.Restart),
            label = "skeletonShimmer",
        )
    } else {
        null
    }
    CompositionLocalProvider(LocalSkeletonProgress provides progress) {
        Box(modifier = modifier.clearAndSetSemantics { contentDescription = loadingLabel }) {
            content()
        }
    }
}

/** A line of text that is still loading. Give it the width the text will have; its height is fixed (`skeletonLine`) and does not follow the text size. */
@Composable
fun BatSkeletonLine(modifier: Modifier = Modifier, widthFraction: Float = DEFAULT_LINE_FRACTION) {
    BatSkeletonBlock(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(BatDesign.sizing.skeletonLine),
        shape = BatDesign.shapes.small,
    )
}

/** A rectangle that is still loading, such as a card or an image; the caller sets its size. */
@Composable
fun BatSkeletonBlock(modifier: Modifier = Modifier, shape: Shape = BatDesign.shapes.medium) {
    val colors = BatDesign.colors
    val progress = LocalSkeletonProgress.current
    val highlight = colors.surface.copy(alpha = SHIMMER_HIGHLIGHT_ALPHA)
    Box(
        modifier = modifier
            .clip(shape)
            .background(colors.border)
            .drawWithContent {
                drawContent()
                if (progress != null) {
                    // A soft band of light, as wide as the block, sweeping from just left of it to just right of it.
                    val startX = size.width * (progress.value * 2 - 1)
                    drawRect(
                        brush = Brush.horizontalGradient(
                            colors = listOf(Color.Transparent, highlight, Color.Transparent),
                            startX = startX,
                            endX = startX + size.width,
                        ),
                    )
                }
            },
    )
}

/** A round picture that is still loading, such as an avatar. */
@Composable
fun BatSkeletonCircle(size: Dp, modifier: Modifier = Modifier) {
    BatSkeletonBlock(modifier = modifier.size(size), shape = BatDesign.shapes.full)
}

/** Whether the system animates at all: a zero animator duration scale (a developer or accessibility setting) turns it off. */
@Composable
private fun animationsEnabled(): Boolean {
    val resolver = LocalContext.current.contentResolver
    return remember(resolver) { Settings.Global.getFloat(resolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) != 0f }
}

@BatScreenPreview
@Composable
private fun BatSkeletonCardPreview() {
    BatPreviewSurface {
        BatSkeleton(loadingLabel = "Loading", modifier = Modifier.fillMaxWidth()) {
            Row(horizontalArrangement = Arrangement.spacedBy(BatDesign.spacing.md), verticalAlignment = Alignment.CenterVertically) {
                BatSkeletonCircle(size = BatDesign.sizing.avatarSmall)
                Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm), modifier = Modifier.fillMaxWidth()) {
                    BatSkeletonLine(widthFraction = 0.6f)
                    BatSkeletonLine()
                }
            }
        }
    }
}

@BatScreenPreview
@Composable
private fun BatSkeletonBlockPreview() {
    BatPreviewSurface {
        BatSkeleton(loadingLabel = "Loading", modifier = Modifier.fillMaxWidth()) {
            Column(verticalArrangement = Arrangement.spacedBy(BatDesign.spacing.md)) {
                BatSkeletonBlock(modifier = Modifier.fillMaxWidth().height(BatDesign.sizing.chartHeight))
                BatSkeletonLine(widthFraction = 0.4f)
            }
        }
    }
}
