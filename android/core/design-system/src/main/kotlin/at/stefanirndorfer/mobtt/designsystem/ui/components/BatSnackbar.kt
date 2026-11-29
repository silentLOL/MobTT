package at.stefanirndorfer.mobtt.designsystem.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarVisuals
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.theme.BatShadow
import at.stefanirndorfer.mobtt.designsystem.theme.batShadow

/** What a snackbar says about itself: [Error] for something that went wrong, [Info] for everything else. */
enum class BatSnackbarVariant { Error, Info }

/** A short message that comes and goes by itself, with an optional [actionLabel] (such as "Try again") that calls [onAction]. */
@Composable
fun BatSnackbar(
    message: String,
    modifier: Modifier = Modifier,
    variant: BatSnackbarVariant = BatSnackbarVariant.Info,
    actionLabel: String? = null,
    onAction: () -> Unit = {},
) {
    val colors = BatDesign.colors
    val shape = BatDesign.shapes.large
    val (container, content) = when (variant) {
        BatSnackbarVariant.Error -> colors.danger to colors.onDanger
        BatSnackbarVariant.Info -> colors.toast to colors.onToast
    }
    Row(
        modifier = modifier
            .widthIn(max = BatDesign.sizing.maxContentWidth)
            .batShadow(BatShadow.XL, shape)
            .background(container, shape)
            .padding(start = BatDesign.spacing.lg, top = BatDesign.spacing.xs, bottom = BatDesign.spacing.xs, end = BatDesign.spacing.xs)
            .defaultMinSize(minHeight = BatDesign.sizing.minTouchTarget)
            .semantics { liveRegion = LiveRegionMode.Polite },
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(BatDesign.spacing.sm),
    ) {
        Text(
            text = message,
            color = content,
            style = BatDesign.typography.captionStrong,
            modifier = Modifier
                .weight(1f)
                .padding(vertical = BatDesign.spacing.sm),
        )
        if (actionLabel != null) {
            Box(
                modifier = Modifier
                    .defaultMinSize(minWidth = BatDesign.sizing.minTouchTarget, minHeight = BatDesign.sizing.minTouchTarget)
                    .clickable(role = Role.Button, onClick = onAction)
                    .padding(horizontal = BatDesign.spacing.md),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = actionLabel,
                    color = content,
                    style = BatDesign.typography.captionStrong,
                    textAlign = TextAlign.Center,
                )
            }
        }
    }
}

/** What [BatSnackbarHost] shows: Material's snackbar queue, carrying the [variant] to the content. */
class BatSnackbarVisuals(
    override val message: String,
    override val actionLabel: String? = null,
    val variant: BatSnackbarVariant = BatSnackbarVariant.Info,
) : SnackbarVisuals {
    override val withDismissAction: Boolean = false

    // A message that carries an action stays longer, so it can be read and acted on.
    override val duration: SnackbarDuration = when (actionLabel) {
        null -> SnackbarDuration.Short
        else -> SnackbarDuration.Long
    }
}

/** Shows [BatSnackbarVisuals] posted to [hostState]. Place it in the scaffold's snackbar slot so it sits above the bottom bar. */
@Composable
fun BatSnackbarHost(hostState: SnackbarHostState, modifier: Modifier = Modifier) {
    SnackbarHost(hostState = hostState, modifier = modifier) { data ->
        val visuals = data.visuals
        BatSnackbar(
            message = visuals.message,
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = BatDesign.spacing.lg),
            variant = (visuals as? BatSnackbarVisuals)?.variant ?: BatSnackbarVariant.Info,
            actionLabel = visuals.actionLabel,
            onAction = data::performAction,
        )
    }
}

@BatScreenPreview
@Composable
private fun BatSnackbarErrorWithActionPreview() {
    BatPreviewSurface {
        BatSnackbar(
            message = "No internet connection",
            modifier = Modifier.fillMaxWidth(),
            variant = BatSnackbarVariant.Error,
            actionLabel = "Try again",
        )
    }
}

@BatScreenPreview
@Composable
private fun BatSnackbarInfoPreview() {
    BatPreviewSurface {
        BatSnackbar(message = "Settings saved", modifier = Modifier.fillMaxWidth())
    }
}

@BatScreenPreview
@Composable
private fun BatSnackbarLongMessagePreview() {
    BatPreviewSurface {
        BatSnackbar(
            message = "Your favourite players were saved and will be synced the next time you are online",
            modifier = Modifier.fillMaxWidth(),
            variant = BatSnackbarVariant.Info,
            actionLabel = "Undo",
        )
    }
}
