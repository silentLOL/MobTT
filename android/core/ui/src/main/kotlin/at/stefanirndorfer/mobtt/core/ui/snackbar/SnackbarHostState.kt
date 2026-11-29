package at.stefanirndorfer.mobtt.core.ui.snackbar

import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalResources
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSnackbarVisuals

/**
 * A host state that shows what [controller] is sent, one message at a time. Give it to `BatSnackbarHost` in the
 * scaffold's snackbar slot, so the snackbar sits above the bottom bar.
 */
@Composable
fun rememberSnackbarHostState(controller: SnackbarController): SnackbarHostState {
    val hostState = remember { SnackbarHostState() }
    val resources = LocalResources.current
    LaunchedEffect(controller, hostState) {
        while (true) {
            val message = controller.next()
            try {
                val result = hostState.showSnackbar(
                    BatSnackbarVisuals(
                        message = resources.getString(message.textRes),
                        actionLabel = message.actionRes?.let(resources::getString),
                        variant = message.variant,
                    ),
                )
                if (result == SnackbarResult.ActionPerformed) {
                    message.onAction?.invoke()
                }
            } finally {
                controller.finished(message)
            }
        }
    }
    return hostState
}
