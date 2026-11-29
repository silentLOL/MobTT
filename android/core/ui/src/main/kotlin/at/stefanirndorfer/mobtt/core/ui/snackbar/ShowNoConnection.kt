package at.stefanirndorfer.mobtt.core.ui.snackbar

import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.noConnectionShown

/**
 * Tells the user the device has no internet connection, once per screen: a repeat of the message already showing or
 * waiting is dropped, and `no_connection_shown` is sent only when the message was kept. [onRetry] is the screen's own
 * retry; leave it out when the screen has none.
 */
fun SnackbarController.showNoConnection(analytics: AnalyticsTracker, screen: String, onRetry: (() -> Unit)? = null) {
    if (show(SnackbarMessage.noConnection(onRetry))) {
        analytics.noConnectionShown(screen)
    }
}
