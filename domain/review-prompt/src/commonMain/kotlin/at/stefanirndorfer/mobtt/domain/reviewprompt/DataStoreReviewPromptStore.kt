package at.stefanirndorfer.mobtt.domain.reviewprompt

import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import kotlinx.coroutines.flow.first
import kotlinx.datetime.LocalDate
import kotlin.time.Instant

private val firstLaunchKey = longPreferencesKey("review_prompt_first_launch_ms")
private val launchCountKey = intPreferencesKey("review_prompt_launch_count")
private val viewCountKey = intPreferencesKey("review_prompt_view_count")
private val viewDayCountKey = intPreferencesKey("review_prompt_view_day_count")
private val lastViewDayKey = longPreferencesKey("review_prompt_last_view_epoch_day")
private val lastRequestKey = longPreferencesKey("review_prompt_last_request_ms")
private val lastRequestVersionKey = stringPreferencesKey("review_prompt_last_request_version")

/** An absent key is a cleared field, so [ReviewPromptState]'s defaults are exactly an install that never counted anything. */
internal class DataStoreReviewPromptStore(
    private val dataStore: DataStore<Preferences>,
) : ReviewPromptStore {
    override suspend fun read(): ReviewPromptState = dataStore.data.first().toState()

    override suspend fun update(transform: (ReviewPromptState) -> ReviewPromptState) {
        dataStore.edit { preferences -> preferences.write(transform(preferences.toState())) }
    }
}

private fun Preferences.toState() = ReviewPromptState(
    firstLaunch = this[firstLaunchKey]?.let(Instant::fromEpochMilliseconds),
    launchCount = this[launchCountKey] ?: 0,
    viewCount = this[viewCountKey] ?: 0,
    viewDayCount = this[viewDayCountKey] ?: 0,
    lastViewDay = this[lastViewDayKey]?.let { LocalDate.fromEpochDays(it) },
    lastRequest = this[lastRequestKey]?.let(Instant::fromEpochMilliseconds),
    lastRequestVersion = this[lastRequestVersionKey],
)

private fun MutablePreferences.write(state: ReviewPromptState) {
    set(firstLaunchKey, state.firstLaunch?.toEpochMilliseconds())
    set(launchCountKey, state.launchCount)
    set(viewCountKey, state.viewCount)
    set(viewDayCountKey, state.viewDayCount)
    set(lastViewDayKey, state.lastViewDay?.toEpochDays())
    set(lastRequestKey, state.lastRequest?.toEpochMilliseconds())
    set(lastRequestVersionKey, state.lastRequestVersion)
}

private fun <T> MutablePreferences.set(
    key: Preferences.Key<T>,
    value: T?,
) {
    if (value == null) {
        remove(key)
    } else {
        this[key] = value
    }
}
