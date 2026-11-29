package at.stefanirndorfer.mobtt.core.ui.snackbar

import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.domain.club.NoConnectionReports
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ShowNoConnectionWhenReportedTest {
    private val controller = SnackbarController()
    private val reports = NoConnectionReports()
    private val analytics = RecordingAnalyticsTracker()

    @Test
    fun aReportShowsOneSnackbarWithoutAnActionAndSendsTheEventOnce() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.showNoConnectionWhenReported(reports, analytics) }

        reports.report()

        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = null)), controller.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "stale_data"))), analytics.events)
    }

    @Test
    fun aRepeatWhileTheMessageIsUpAddsNoSecondOneAndNoSecondEvent() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.showNoConnectionWhenReported(reports, analytics) }

        reports.report()
        reports.report()

        assertEquals(1, controller.messages.size)
        assertEquals(1, analytics.events.size)
    }

    @Test
    fun nothingIsShownWithoutAReport() = runTest {
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { controller.showNoConnectionWhenReported(reports, analytics) }

        assertEquals(emptyList(), controller.messages)
        assertEquals(emptyList(), analytics.events)
    }
}
