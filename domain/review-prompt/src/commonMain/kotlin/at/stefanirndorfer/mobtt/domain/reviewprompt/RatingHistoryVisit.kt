package at.stefanirndorfer.mobtt.domain.reviewprompt

import kotlinx.datetime.TimeZone
import kotlin.time.Clock

/** Hands out one [RatingHistoryVisit] per visit to Player detail. */
class RatingHistoryVisits internal constructor(
    private val store: ReviewPromptStore,
    private val clock: Clock = Clock.System,
    private val settings: ReviewPromptSettings,
    private val requests: ReviewPromptRequests,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) {
    fun start(): RatingHistoryVisit = RatingHistoryVisit(store, clock, settings, requests, timeZone)
}

/**
 * One visit to Player detail. The Rating history counts as viewed once per visit, however often it reloads, and a visit
 * in which anything was Unavailable never asks for a review.
 */
class RatingHistoryVisit internal constructor(
    private val store: ReviewPromptStore,
    private val clock: Clock,
    private val settings: ReviewPromptSettings,
    private val requests: ReviewPromptRequests,
    private val timeZone: TimeZone,
) {
    private var viewed = false
    private var unavailable = false

    suspend fun onRatingHistoryLoaded() {
        if (viewed) {
            return
        }
        viewed = true
        val today = clock.now().localDate(timeZone)
        store.update { it.withView(today) }
    }

    fun onUnavailable() {
        unavailable = true
    }

    /**
     * Call as the user leaves Player detail. Asks the platform for a review when one is due, and returns whether it did,
     * so the ViewModel can log the request.
     */
    suspend fun onLeave(): Boolean {
        if (!viewed || unavailable) {
            return false
        }
        val now = clock.now()
        if (!store.read().isDue(settings, now, timeZone)) {
            return false
        }
        store.update { it.withRequest(now, settings.appVersion) }
        requests.request()
        return true
    }
}
