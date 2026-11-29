package at.stefanirndorfer.mobtt.core.ui.snackbar

import kotlinx.coroutines.async
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runTest
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertSame

class SnackbarControllerTest {
    private val controller = SnackbarController()
    private val first = SnackbarMessage(textRes = 1)
    private val second = SnackbarMessage(textRes = 2)

    @Test
    fun messagesComeOutInTheOrderTheyWereShown() = runTest {
        controller.show(first)
        controller.show(second)

        assertSame(first, controller.next())
        controller.finished(first)
        assertSame(second, controller.next())
    }

    @Test
    fun aMessageIsNotHandedOutWhileAnotherIsStillShowing() = runTest {
        controller.show(first)
        controller.show(second)
        controller.next()

        val next = async { controller.next() }
        advanceUntilIdle()
        assertFalse(next.isCompleted)

        controller.finished(first)
        advanceUntilIdle()
        assertSame(second, next.await())
    }

    @Test
    fun nextWaitsForAMessage() = runTest {
        val next = async { controller.next() }
        advanceUntilIdle()
        assertFalse(next.isCompleted)

        controller.show(first)
        assertSame(first, next.await())
    }

    @Test
    fun anIdenticalMessageWhileItIsShowingIsDropped() = runTest {
        controller.show(first)
        controller.next()

        controller.show(SnackbarMessage(textRes = 1))
        controller.finished(first)

        val next = async { controller.next() }
        advanceUntilIdle()
        assertFalse(next.isCompleted)
        next.cancel()
    }

    @Test
    fun anIdenticalMessageAsTheLastWaitingOneIsDropped() = runTest {
        controller.show(first)
        controller.show(second)
        controller.show(SnackbarMessage(textRes = 2))

        assertSame(first, controller.next())
        controller.finished(first)
        assertSame(second, controller.next())
        controller.finished(second)

        val next = async { controller.next() }
        advanceUntilIdle()
        assertFalse(next.isCompleted)
        next.cancel()
    }

    @Test
    fun theSameMessageCanBeShownAgainOnceItIsFinished() = runTest {
        controller.show(first)
        controller.finished(controller.next())

        controller.show(SnackbarMessage(textRes = 1))

        assertEquals(first, controller.next())
    }

    @Test
    fun theActionDoesNotMakeMessagesDiffer() {
        val a = SnackbarMessage.noConnection(onRetry = {})
        val b = SnackbarMessage.noConnection(onRetry = {})

        assertEquals(a, b)
    }

    @Test
    fun aMessageWithoutAnActionDiffersFromOneWithAnAction() {
        assertFalse(SnackbarMessage.noConnection(onRetry = {}) == SnackbarMessage.noConnection(onRetry = null))
    }

    @Test
    fun showSaysWhetherTheMessageWasKept() {
        assertEquals(true, controller.show(first))
        assertEquals(false, controller.show(SnackbarMessage(textRes = 1)))
        assertEquals(true, controller.show(second))
    }

    @Test
    fun messagesListsWhatIsShowingThenWhatWaits() = runTest {
        controller.show(first)
        controller.show(second)
        controller.next()

        assertEquals(listOf(first, second), controller.messages)
    }
}
