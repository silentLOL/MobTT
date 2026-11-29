package at.stefanirndorfer.mobtt.core.ui

import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flatMapLatest

/** Lets a ViewModel restart its streams when the user taps Retry. */
class RetryTrigger {
    private val count = MutableStateFlow(0)

    fun retry() {
        count.value++
    }

    /** Collects the flow from [block], and collects a fresh one after every [retry]. */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun <T> restarting(block: () -> Flow<T>): Flow<T> = count.flatMapLatest { block() }
}

/**
 * Falls back to [fallback] and ends the stream when XTTV is unreachable and nothing is cached. [onNoConnection] also
 * runs when the cause was the device having no internet connection, so the screen can say so.
 */
fun <T> Flow<T>.catchUnavailable(fallback: T, onNoConnection: () -> Unit = {}): Flow<T> = catch { e ->
    if (e is DataUnavailable) {
        if (e is NoConnection) {
            onNoConnection()
        }
        emit(fallback)
    } else {
        throw e
    }
}
