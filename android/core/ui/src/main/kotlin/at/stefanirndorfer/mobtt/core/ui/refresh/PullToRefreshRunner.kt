package at.stefanirndorfer.mobtt.core.ui.refresh

import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.pullToRefresh
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.core.ui.snackbar.showNoConnection
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import co.touchlab.kermit.Logger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.launch

/**
 * Runs the user's pull to refresh for one screen (ADR-0016). It owns the "is refreshing" flag that drives the native
 * spinner, ignores a pull while one is running, and reports the outcome: analytics, a log line and, on failure, one
 * snackbar. A no-connection failure shows the existing "No internet connection" snackbar, any other failure
 * "Couldn't refresh". [onRetry] is what the no-connection snackbar's action runs.
 */
class PullToRefreshRunner(
    private val scope: CoroutineScope,
    private val screen: String,
    private val analytics: AnalyticsTracker,
    private val snackbar: SnackbarController,
    private val onRetry: () -> Unit,
) {
    private val running = MutableStateFlow(false)
    val isRefreshing: StateFlow<Boolean> = running

    /**
     * Runs [refresh], which reads fresh data with forced reads, applies it to the screen and throws when a read fails.
     * Does nothing while a refresh is already running.
     */
    fun launch(refresh: suspend () -> Unit) {
        if (!running.compareAndSet(expect = false, update = true)) {
            return
        }
        logger.i { "Pull to refresh on $screen" }
        scope.launch {
            try {
                refresh()
                analytics.pullToRefresh(screen, success = true)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // The throwable is not logged: a DataUnavailable message carries the XTTV address.
                logger.e { "Pull to refresh failed on $screen: ${e::class.simpleName}" }
                analytics.pullToRefresh(screen, success = false)
                if (e is NoConnection) {
                    snackbar.showNoConnection(analytics, screen, onRetry)
                } else {
                    snackbar.show(SnackbarMessage.refreshFailed())
                }
            } finally {
                running.value = false
            }
        }
    }

    private companion object {
        val logger = Logger.withTag("PullToRefresh")
    }
}
