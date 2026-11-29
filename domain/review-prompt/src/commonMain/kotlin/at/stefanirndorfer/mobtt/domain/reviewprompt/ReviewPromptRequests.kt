package at.stefanirndorfer.mobtt.domain.reviewprompt

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/**
 * Emits when the policy decides a Review prompt is due. The native shell collects it and launches the platform's own
 * review request, so no ViewModel needs a `Context` or a scene. A request nobody is collecting is dropped; the policy
 * has already recorded it.
 */
class ReviewPromptRequests internal constructor() {
    private val shared = MutableSharedFlow<Unit>(extraBufferCapacity = 1)

    val requests: Flow<Unit> = shared.asSharedFlow()

    internal fun request() {
        shared.tryEmit(Unit)
    }
}
