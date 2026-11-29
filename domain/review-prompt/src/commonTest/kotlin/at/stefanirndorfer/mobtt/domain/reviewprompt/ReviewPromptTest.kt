package at.stefanirndorfer.mobtt.domain.reviewprompt

import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest
import kotlinx.datetime.TimeZone
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.time.Clock
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private class InMemoryStore : ReviewPromptStore {
    private var state = ReviewPromptState()

    override suspend fun read() = state

    override suspend fun update(transform: (ReviewPromptState) -> ReviewPromptState) {
        state = transform(state)
    }
}

private class FakeClock(private var now: Instant) : Clock {
    override fun now() = now

    fun advance(by: Duration) {
        now += by
    }
}

/**
 * The module wired the way the app does it, over a store and a clock the test controls. Two harnesses over one store
 * and clock are two app versions of the same install.
 */
@OptIn(ExperimentalCoroutinesApi::class)
private class Harness(
    scope: TestScope,
    private val clock: FakeClock = FakeClock(Instant.parse("2026-01-01T10:00:00Z")),
    private val store: ReviewPromptStore = InMemoryStore(),
    enabled: Boolean = true,
    appVersion: String = "1.0",
) {
    private val requests = ReviewPromptRequests()
    private val recordLaunch = RecordLaunchUseCase(store, clock)
    private val visits = RatingHistoryVisits(
        store = store,
        clock = clock,
        settings = ReviewPromptSettings(enabled, appVersion),
        requests = requests,
        timeZone = TimeZone.UTC,
    )

    var requested = 0
        private set

    init {
        scope.backgroundScope.launch(UnconfinedTestDispatcher(scope.testScheduler)) {
            requests.requests.collect { requested++ }
        }
    }

    fun newVersion(scope: TestScope, appVersion: String) = Harness(scope, clock, store, appVersion = appVersion)

    suspend fun launchApp() = recordLaunch()

    fun visit() = visits.start()

    /** One visit to Player detail: the Rating history loads, then the user leaves. Returns whether it asked. */
    suspend fun view(): Boolean {
        val visit = visit()
        visit.onRatingHistoryLoaded()
        return visit.onLeave()
    }

    fun advance(days: Int) = clock.advance(days.days)

    /** Three launches and three days: past every eligibility floor, with no views yet. */
    suspend fun establish() {
        repeat(3) { launchApp() }
        advance(3)
    }

    /** [first] views today, then [second] views the next day. */
    suspend fun views(first: Int, second: Int) {
        repeat(first) { view() }
        advance(1)
        repeat(second) { view() }
    }
}

class ReviewPromptTest {
    @Test
    fun requestsOnTheFifthViewOnceTheUserIsEstablished() = runTest {
        val app = Harness(this)
        app.establish()
        repeat(3) { app.view() }
        app.advance(1)
        assertEquals(false, app.view())

        assertEquals(true, app.view())

        assertEquals(1, app.requested)
    }

    @Test
    fun fourViewsAreNotEnough() = runTest {
        val app = Harness(this)
        app.establish()

        app.views(first = 2, second = 2)

        assertEquals(0, app.requested)
    }

    @Test
    fun viewsOnASingleDayAreNotEnoughUntilAnotherDayHasOne() = runTest {
        val app = Harness(this)
        app.establish()

        repeat(5) { app.view() }
        assertEquals(0, app.requested)

        app.advance(1)
        app.view()
        assertEquals(1, app.requested)
    }

    @Test
    fun needsThreeLaunches() = runTest {
        val app = Harness(this)
        repeat(2) { app.launchApp() }
        app.advance(3)

        app.views(first = 3, second = 2)
        assertEquals(0, app.requested)

        app.launchApp()
        app.view()
        assertEquals(1, app.requested)
    }

    @Test
    fun needsThreeDaysSinceTheFirstLaunch() = runTest {
        val app = Harness(this)
        repeat(3) { app.launchApp() }
        app.advance(1)

        app.views(first = 3, second = 2)
        assertEquals(0, app.requested)

        app.advance(1)
        app.view()
        assertEquals(1, app.requested)
    }

    @Test
    fun aRequestResetsTheViewCount() = runTest {
        val app = Harness(this)
        app.establish()
        app.views(first = 3, second = 2)
        assertEquals(1, app.requested)

        app.advance(100)
        val update = app.newVersion(this, "2.0")
        update.views(first = 1, second = 1)

        assertEquals(0, update.requested)
    }

    @Test
    fun aRequestResetsTheDayCount() = runTest {
        val app = Harness(this)
        app.establish()
        app.views(first = 3, second = 2)
        assertEquals(1, app.requested)

        app.advance(100)
        val update = app.newVersion(this, "2.0")
        repeat(5) { update.view() }

        assertEquals(0, update.requested)
    }

    @Test
    fun askingAgainWaitsNinetyDaysEvenForANewVersion() = runTest {
        val app = Harness(this)
        app.establish()
        app.views(first = 3, second = 2)

        app.advance(10)
        val update = app.newVersion(this, "2.0")
        update.views(first = 3, second = 2)
        assertEquals(0, update.requested)

        update.advance(78)
        update.view()
        assertEquals(0, update.requested)

        update.advance(1)
        update.view()
        assertEquals(1, update.requested)
    }

    @Test
    fun asksAtMostOncePerAppVersion() = runTest {
        val app = Harness(this)
        app.establish()
        app.views(first = 3, second = 2)

        app.advance(100)
        val sameVersion = app.newVersion(this, "1.0")
        sameVersion.views(first = 3, second = 2)
        assertEquals(0, sameVersion.requested)

        val update = app.newVersion(this, "2.0")
        update.view()
        assertEquals(1, update.requested)
    }

    @Test
    fun aVisitThatWasUnavailableNeverAsks() = runTest {
        val app = Harness(this)
        app.establish()
        app.views(first = 3, second = 1)

        val visit = app.visit()
        visit.onRatingHistoryLoaded()
        visit.onUnavailable()
        visit.onLeave()
        assertEquals(0, app.requested)

        app.view()
        assertEquals(1, app.requested)
    }

    @Test
    fun aVisitWithoutAViewNeverAsksEvenWhenAnAskIsDue() = runTest {
        val off = Harness(this, enabled = false)
        off.establish()
        off.views(first = 3, second = 2)
        val on = off.newVersion(this, "1.0")

        on.visit().onLeave()
        assertEquals(0, on.requested)

        on.view()
        assertEquals(1, on.requested)
    }

    @Test
    fun aVisitCountsOneViewHoweverOftenTheHistoryLoads() = runTest {
        val app = Harness(this)
        app.establish()
        app.view()
        app.advance(1)

        val visit = app.visit()
        repeat(4) { visit.onRatingHistoryLoaded() }
        visit.onLeave()

        assertEquals(0, app.requested)
    }

    @Test
    fun aDisabledFlagNeverAsksButStillCounts() = runTest {
        val store = InMemoryStore()
        val off = Harness(this, store = store, enabled = false)
        off.establish()
        off.views(first = 3, second = 2)
        assertEquals(0, off.requested)

        val on = off.newVersion(this, "1.0")
        on.view()
        assertEquals(1, on.requested)
    }
}
