package at.stefanirndorfer.mobtt.core.ui.snackbar

import kotlinx.coroutines.channels.Channel

/**
 * The app-wide queue of snackbar messages (ADR-0015). Any ViewModel calls [show]; the shell's host takes messages one at
 * a time with [next] and reports each as finished with [finished]. A message equal to the one on screen, or to the last
 * one waiting, is dropped, so several sections failing together, or a retry that fails again while the message is
 * still up, produce one snackbar.
 */
class SnackbarController {
    private val lock = Any()
    private val waiting = ArrayDeque<SnackbarMessage>()
    private var showing: SnackbarMessage? = null
    private val wake = Channel<Unit>(Channel.CONFLATED)

    /** What is on screen first, then what waits. */
    val messages: List<SnackbarMessage>
        get() = synchronized(lock) { listOfNotNull(showing) + waiting }

    /** Queues [message]; false when it was dropped as a repeat of the one showing or the last one waiting. */
    fun show(message: SnackbarMessage): Boolean {
        synchronized(lock) {
            if (message == showing || message == waiting.lastOrNull()) {
                return false
            }
            waiting.addLast(message)
        }
        wake.trySend(Unit)
        return true
    }

    /** Suspends until a message is waiting and the previous one is [finished], then returns it. */
    suspend fun next(): SnackbarMessage {
        while (true) {
            synchronized(lock) {
                if (showing == null) {
                    waiting.removeFirstOrNull()?.let {
                        showing = it
                        return it
                    }
                }
            }
            wake.receive()
        }
    }

    /** The host is done with [message]: it was dismissed, timed out or its action was used. */
    fun finished(message: SnackbarMessage) {
        synchronized(lock) {
            if (showing === message) {
                showing = null
            }
        }
        wake.trySend(Unit)
    }
}
