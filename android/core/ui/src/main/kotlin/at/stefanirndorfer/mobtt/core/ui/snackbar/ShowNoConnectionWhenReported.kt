package at.stefanirndorfer.mobtt.core.ui.snackbar

import at.stefanirndorfer.mobtt.core.analytics.AnalyticsScreen
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.domain.club.NoConnectionReports

/**
 * Says "No internet connection" each time the data sources report that a refresh failed behind cached data, so the
 * user who sees old data learns why it is not fresh. The message has no Retry: the screen shows data and refreshes
 * only when it is opened again. Runs until cancelled.
 */
suspend fun SnackbarController.showNoConnectionWhenReported(reports: NoConnectionReports, analytics: AnalyticsTracker) {
    reports.events.collect { showNoConnection(analytics, AnalyticsScreen.STALE_DATA) }
}
