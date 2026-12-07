package at.stefanirndorfer.mobtt.domain.rating

import at.stefanirndorfer.mobtt.domain.club.DataUnavailable

interface RatingHistoryRepository {
    /**
     * Throws [DataUnavailable] when Ratings Central cannot answer and no history is held. A [forceRefresh] asks again
     * whatever is held and throws when that fails, instead of serving the held history.
     */
    suspend fun getRatingHistory(ratingsCentralId: String, forceRefresh: Boolean = false): RatingHistory
}
