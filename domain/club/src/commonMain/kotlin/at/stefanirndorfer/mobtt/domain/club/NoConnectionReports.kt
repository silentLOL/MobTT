package at.stefanirndorfer.mobtt.domain.club

import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * The data sources tell this when a refresh failed for lack of an internet connection but something cached stood in
 * for it, so no screen saw the failure. The app listens to [events] and says so once. A report nobody is listening
 * to is dropped, and a burst of them is one.
 */
class NoConnectionReports {
    private val reports = MutableSharedFlow<Unit>(extraBufferCapacity = 1, onBufferOverflow = BufferOverflow.DROP_OLDEST)

    val events: Flow<Unit> = reports.asSharedFlow()

    fun report() {
        reports.tryEmit(Unit)
    }
}
