package at.stefanirndorfer.mobtt.core.xttv

import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import at.stefanirndorfer.mobtt.domain.club.NoConnectionReports
import io.ktor.client.HttpClient
import io.ktor.client.engine.mock.MockEngine
import io.ktor.client.engine.mock.respond
import io.ktor.http.HttpHeaders
import io.ktor.http.HttpStatusCode
import io.ktor.http.headersOf
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import nl.adaptivity.xmlutil.serialization.XmlElement
import nl.adaptivity.xmlutil.serialization.XmlSerialName
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource

@Serializable
@XmlSerialName("clubs")
data class SampleClubsXml(val club: List<SampleClubXml> = emptyList())

@Serializable
@XmlSerialName("club")
data class SampleClubXml(@XmlElement(true) val name: String)

private class OfflineFailure : Exception("offline")

@OptIn(ExperimentalCoroutinesApi::class)
class XttvApiTest {
    private val url = "https://example.test/clubs"
    private val ttl = 10.minutes
    private val timeSource = TestTimeSource()
    private var requests = 0
    private var xml = "<clubs><club><name>TTC Olympic</name></club></clubs>"
    private var status = HttpStatusCode.OK
    private var gate: CompletableDeferred<Unit>? = null
    private val reports = NoConnectionReports()
    private var failure: Throwable? = null
    private val api = XttvApi(
        HttpClient(
            MockEngine {
                requests++
                gate?.await()
                failure?.let { throw it }
                respond(xml, status, headersOf(HttpHeaders.ContentType, "application/xml"))
            },
        ),
        timeSource,
        isOffline = { it is OfflineFailure },
        noConnectionReports = reports,
    )

    private suspend fun clubNames() = api.get(url, ttl, SampleClubsXml.serializer()).club.map { it.name }

    private suspend fun forcedClubNames() = api.get(url, ttl, SampleClubsXml.serializer(), forceRefresh = true).club.map { it.name }

    @Test
    fun repeatReadWithinTtlMakesNoSecondRequest() = runTest {
        assertEquals(listOf("TTC Olympic"), clubNames())
        assertEquals(listOf("TTC Olympic"), clubNames())
        assertEquals(1, requests)
    }

    @Test
    fun forcedReadFetchesEvenWhenTheEntryIsFresh() = runTest {
        clubNames()
        xml = "<clubs><club><name>UTTC Wien</name></club></clubs>"

        assertEquals(listOf("UTTC Wien"), forcedClubNames())
        assertEquals(2, requests)
    }

    @Test
    fun forcedReadThatFailsOfflineThrowsNoConnectionInsteadOfServingTheStaleEntry() = runTest {
        clubNames()
        failure = OfflineFailure()

        assertFailsWith<NoConnection> { forcedClubNames() }
    }

    @Test
    fun forcedReadThatFailsForAnotherReasonThrowsDataUnavailable() = runTest {
        clubNames()
        status = HttpStatusCode.InternalServerError

        val thrown = assertFailsWith<DataUnavailable> { forcedClubNames() }
        assertEquals(false, thrown is NoConnection)
    }

    @Test
    fun afterAFailedForcedReadTheFreshEntryIsStillServedWithoutARequest() = runTest {
        clubNames()
        failure = OfflineFailure()
        assertFailsWith<NoConnection> { forcedClubNames() }
        failure = null
        xml = "<clubs><club><name>Should not be read</name></club></clubs>"
        requests = 0

        assertEquals(listOf("TTC Olympic"), clubNames())
        assertEquals(0, requests)
    }

    @Test
    fun afterAFailedForcedReadAnExpiredEntryIsRefreshedAtOnceWithoutABackoff() = runTest {
        clubNames()
        timeSource += ttl + 1.minutes
        status = HttpStatusCode.InternalServerError
        assertFailsWith<DataUnavailable> { forcedClubNames() }
        status = HttpStatusCode.OK
        xml = "<clubs><club><name>UTTC Wien</name></club></clubs>"

        assertEquals(listOf("UTTC Wien"), clubNames())
    }

    @Test
    fun failedForcedReadDoesNotReportTheStaleEntryAsHidingAFailure() = runTest {
        val seen = reported()
        clubNames()
        failure = OfflineFailure()

        assertFailsWith<NoConnection> { forcedClubNames() }

        assertEquals(0, seen.size)
    }

    @Test
    fun forcedReadIgnoresThePauseAfterAFailedPassiveRead() = runTest {
        clubNames()
        timeSource += ttl + 1.minutes
        status = HttpStatusCode.InternalServerError
        clubNames()
        status = HttpStatusCode.OK
        xml = "<clubs><club><name>UTTC Wien</name></club></clubs>"

        assertEquals(listOf("UTTC Wien"), forcedClubNames())
    }

    @Test
    fun successfulForcedReadReplacesTheEntryForLaterPassiveReads() = runTest {
        clubNames()
        xml = "<clubs><club><name>UTTC Wien</name></club></clubs>"
        forcedClubNames()
        xml = "<clubs><club><name>Should not be read</name></club></clubs>"
        requests = 0

        assertEquals(listOf("UTTC Wien"), clubNames())
        assertEquals(0, requests)
    }

    @Test
    fun readAfterTtlFetchesAgain() = runTest {
        clubNames()
        xml = "<clubs><club><name>UTTC Wien</name></club></clubs>"
        timeSource += ttl + 1.minutes

        assertEquals(listOf("UTTC Wien"), clubNames())
        assertEquals(2, requests)
    }

    @Test
    fun failedRefreshServesTheStaleEntry() = runTest {
        clubNames()
        xml = "<clubs><club><name>Should not be read</name></club></clubs>"
        status = HttpStatusCode.InternalServerError
        timeSource += ttl + 1.minutes

        assertEquals(listOf("TTC Olympic"), clubNames())
    }

    @Test
    fun failureWithNothingCachedThrowsDataUnavailable() = runTest {
        status = HttpStatusCode.ServiceUnavailable

        assertFailsWith<DataUnavailable> { clubNames() }
    }

    @Test
    fun offlineFailureWithNothingCachedThrowsNoConnection() = runTest {
        failure = OfflineFailure()

        assertFailsWith<NoConnection> { clubNames() }
    }

    @Test
    fun serverErrorWithNothingCachedIsNotNoConnection() = runTest {
        status = HttpStatusCode.ServiceUnavailable

        val thrown = assertFailsWith<DataUnavailable> { clubNames() }
        assertEquals(false, thrown is NoConnection)
    }

    private fun TestScope.reported() = mutableListOf<Unit>().also { seen ->
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { reports.events.toList(seen) }
    }

    @Test
    fun offlineFailedRefreshReportsThatTheStaleEntryHidIt() = runTest {
        val seen = reported()
        clubNames()
        failure = OfflineFailure()
        timeSource += ttl + 1.minutes

        clubNames()

        assertEquals(1, seen.size)
    }

    @Test
    fun aServerErrorBehindAStaleEntryIsNotReported() = runTest {
        val seen = reported()
        clubNames()
        status = HttpStatusCode.InternalServerError
        timeSource += ttl + 1.minutes

        clubNames()

        assertEquals(0, seen.size)
    }

    @Test
    fun offlineWithNothingCachedThrowsAndIsNotReported() = runTest {
        val seen = reported()
        failure = OfflineFailure()

        assertFailsWith<NoConnection> { clubNames() }

        assertEquals(0, seen.size)
    }

    @Test
    fun offlineFailedRefreshStillServesTheStaleEntry() = runTest {
        clubNames()
        failure = OfflineFailure()
        timeSource += ttl + 1.minutes

        assertEquals(listOf("TTC Olympic"), clubNames())
    }

    @Test
    fun unparsableAnswerWithNothingCachedThrowsDataUnavailable() = runTest {
        xml = "<html>maintenance"

        assertFailsWith<DataUnavailable> { clubNames() }
    }

    @Test
    fun unknownElementsAreIgnored() = runTest {
        xml = "<clubs><club><name>TTC Olympic</name><founded>1971</founded></club><note>new</note></clubs>"

        assertEquals(listOf("TTC Olympic"), clubNames())
    }

    @Test
    fun emptyAnswerIsAnEmptyListNotAnError() = runTest {
        xml = "<clubs/>"

        assertEquals(emptyList(), clubNames())
    }

    @Test
    fun identicalConcurrentReadsShareOneRequest() = runTest {
        val release = CompletableDeferred<Unit>().also { gate = it }

        val reads = List(3) { async { clubNames() } }
        runCurrent()
        release.complete(Unit)

        assertEquals(List(3) { listOf("TTC Olympic") }, reads.awaitAll())
        assertEquals(1, requests)
    }

    @Test
    fun aForcedReadSharesTheRequestAlreadyInFlight() = runTest {
        val release = CompletableDeferred<Unit>().also { gate = it }

        val reads = listOf(async { clubNames() }, async { forcedClubNames() }, async { forcedClubNames() })
        runCurrent()
        release.complete(Unit)

        assertEquals(List(3) { listOf("TTC Olympic") }, reads.awaitAll())
        assertEquals(1, requests)
    }

    @Test
    fun aPassiveReadSharingAFailedForcedRequestStillGetsTheStaleEntry() = runTest {
        clubNames()
        timeSource += ttl + 1.minutes
        val release = CompletableDeferred<Unit>().also { gate = it }
        failure = IllegalStateException("boom")

        val forced = async { runCatching { forcedClubNames() } }
        val passive = async { clubNames() }
        runCurrent()
        release.complete(Unit)

        assertEquals(true, forced.await().exceptionOrNull() is DataUnavailable)
        assertEquals(listOf("TTC Olympic"), passive.await())
    }

    @Test
    fun readersArrivingAroundCompletionNeverSendASecondRequest() = runTest {
        val rounds = 40
        repeat(rounds) {
            timeSource += ttl + 1.minutes
            withContext(Dispatchers.Default) {
                List(100) { async { clubNames() } }.awaitAll()
            }
        }

        assertEquals(rounds, requests)
    }

    @Test
    fun afterAFailedRefreshReadsDoNotRetryUntilTheBackoffPasses() = runTest {
        clubNames()
        xml = "<clubs><club><name>UTTC Wien</name></club></clubs>"
        status = HttpStatusCode.ServiceUnavailable
        timeSource += ttl + 1.minutes

        assertEquals(listOf("TTC Olympic"), clubNames())
        assertEquals(listOf("TTC Olympic"), clubNames())
        assertEquals(2, requests)

        status = HttpStatusCode.OK
        timeSource += 2.minutes

        assertEquals(listOf("UTTC Wien"), clubNames())
        assertEquals(3, requests)
    }
}
