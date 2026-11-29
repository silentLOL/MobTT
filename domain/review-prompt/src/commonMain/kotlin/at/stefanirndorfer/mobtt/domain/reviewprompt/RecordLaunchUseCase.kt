package at.stefanirndorfer.mobtt.domain.reviewprompt

import kotlin.time.Clock

/** Call once per cold start; the first call also records the first launch. */
class RecordLaunchUseCase internal constructor(
    private val store: ReviewPromptStore,
    private val clock: Clock = Clock.System,
) {
    suspend operator fun invoke() {
        val now = clock.now()
        store.update { it.withLaunch(now) }
    }
}
