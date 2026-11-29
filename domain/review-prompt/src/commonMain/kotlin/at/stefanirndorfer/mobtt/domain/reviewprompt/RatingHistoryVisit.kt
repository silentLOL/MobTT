package at.stefanirndorfer.mobtt.domain.reviewprompt

import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.datetime.TimeZone
import kotlin.concurrent.Volatile
import kotlin.time.Clock

/** Hands out one [RatingHistoryVisit] per visit to Player detail. */
class RatingHistoryVisits(
    private val store: ReviewPromptStore,
    private val settings: ReviewPromptSettings,
    private val requests: ReviewPromptRequests,
    private val clock: Clock = Clock.System,
    private val timeZone: TimeZone = TimeZone.currentSystemDefault(),
) {
    fun start(): RatingHistoryVisit = RatingHistoryVisit(store, clock, settings, requests, timeZone)
}

/**
 * One visit to Player detail. The Rating history counts as viewed once per visit, however often it reloads, and a visit
 * in which anything was Unavailable never asks for a review. Safe to call from any thread: a screen reports from the
 * main thread but leaves from whatever scope outlives it.
 */
class RatingHistoryVisit internal constructor(
    private val store: ReviewPromptStore,
    private val clock: Clock,
    private val settings: ReviewPromptSettings,
    private val requests: ReviewPromptRequests,
    private val timeZone: TimeZone,
) {
    private val lock = Mutex()
    private var viewed = false

    @Volatile
    private var unavailable = false

    suspend fun onRatingHistoryLoaded() {
        lock.withLock {
            if (viewed) {
                return
            }
            viewed = true
            val today = clock.now().localDate(timeZone)
            store.update { it.withView(today) }
        }
    }

    fun onUnavailable() {
        unavailable = true
    }

    /**
     * Call as the user leaves Player detail. Asks the platform for a review when one is due, and returns whether it did,
     * so the ViewModel can log the request.
     */
    suspend fun onLeave(): Boolean = lock.withLock {
        if (!viewed || unavailable) {
            return@withLock false
        }
        val now = clock.now()
        if (!store.read().isDue(settings, now, timeZone)) {
            return@withLock false
        }
        store.update { it.withRequest(now, settings.appVersion) }
        requests.request()
        true
    }
}
