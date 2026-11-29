package at.stefanirndorfer.mobtt.domain.reviewprompt

import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.LocalDate
import okio.FileSystem
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Instant

class DataStoreReviewPromptStoreTest {
    private val file = FileSystem.SYSTEM_TEMPORARY_DIRECTORY / "batmate-${Random.nextLong()}.preferences_pb"

    private fun openStore(scope: CoroutineScope) = DataStoreReviewPromptStore(
        PreferenceDataStoreFactory.createWithPath(scope = scope, produceFile = { file }),
    )

    @Test
    fun startsWithNothingRecorded() = runTest {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)

        assertEquals(ReviewPromptState(), openStore(scope).read())

        scope.cancel()
    }

    @Test
    fun countersSurviveARestart() = runTest {
        val saved = ReviewPromptState(
            firstLaunch = Instant.parse("2026-01-01T10:00:00Z"),
            launchCount = 4,
            viewCount = 3,
            viewDayCount = 2,
            lastViewDay = LocalDate(2026, 1, 5),
            lastRequest = Instant.parse("2026-02-01T08:30:00Z"),
            lastRequestVersion = "1.2",
        )
        val first = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        openStore(first).update { saved }
        first.cancel()

        val second = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        assertEquals(saved, openStore(second).read())
        second.cancel()
    }

    @Test
    fun aClearedFieldIsRemoved() = runTest {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val store = openStore(scope)
        store.update { ReviewPromptState(viewCount = 5, viewDayCount = 2, lastViewDay = LocalDate(2026, 1, 5)) }

        store.update { it.copy(viewCount = 0, viewDayCount = 0, lastViewDay = null) }

        assertEquals(ReviewPromptState(), store.read())
        scope.cancel()
    }
}
