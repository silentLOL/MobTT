package at.stefanirndorfer.mobtt.core.ui.snackbar

import androidx.annotation.StringRes
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatSnackbarVariant

/**
 * A message for the app-wide snackbar. It names its text by resource, so a ViewModel can send it without a Context.
 * Two messages are equal when they say the same thing; the [onAction] they run does not count, so a repeat of the same
 * message from the same screen is recognised and dropped.
 */
class SnackbarMessage(
    @StringRes val textRes: Int,
    val variant: BatSnackbarVariant = BatSnackbarVariant.Info,
    @StringRes val actionRes: Int? = null,
    val onAction: (() -> Unit)? = null,
) {
    override fun equals(other: Any?): Boolean = other is SnackbarMessage &&
        textRes == other.textRes &&
        variant == other.variant &&
        actionRes == other.actionRes

    override fun hashCode(): Int = 31 * (31 * textRes + variant.hashCode()) + (actionRes ?: 0)

    companion object {
        /** The device has no internet connection; [onRetry] runs the same reload as the screen's own retry. */
        fun noConnection(onRetry: (() -> Unit)? = null) = SnackbarMessage(
            textRes = R.string.core_snackbar_no_connection,
            variant = BatSnackbarVariant.Error,
            actionRes = onRetry?.let { R.string.core_section_retry_button },
            onAction = onRetry,
        )

        /** A user's pull to refresh failed for a reason other than having no connection; the old content stays. */
        fun refreshFailed() = SnackbarMessage(
            textRes = R.string.core_snackbar_refresh_failed,
            variant = BatSnackbarVariant.Error,
        )
    }
}
