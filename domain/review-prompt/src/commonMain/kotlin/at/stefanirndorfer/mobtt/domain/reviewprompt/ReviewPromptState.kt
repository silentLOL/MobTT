package at.stefanirndorfer.mobtt.domain.reviewprompt

import kotlinx.datetime.LocalDate
import kotlin.time.Instant

/**
 * What the policy remembers between launches. Counters start at the first launch and survive app updates; only a
 * request resets the view counters.
 */
data class ReviewPromptState(
    val firstLaunch: Instant? = null,
    val launchCount: Int = 0,
    val viewCount: Int = 0,
    /** Distinct local days with a view since the last request. */
    val viewDayCount: Int = 0,
    val lastViewDay: LocalDate? = null,
    val lastRequest: Instant? = null,
    val lastRequestVersion: String? = null,
)

/** Where the counters live: DataStore in the app, an in-memory fake in tests. */
interface ReviewPromptStore {
    suspend fun read(): ReviewPromptState

    suspend fun update(transform: (ReviewPromptState) -> ReviewPromptState)
}
