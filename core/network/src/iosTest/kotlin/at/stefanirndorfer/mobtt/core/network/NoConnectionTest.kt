package at.stefanirndorfer.mobtt.core.network

import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSError
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorNotConnectedToInternet
import platform.Foundation.NSURLErrorTimedOut
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NoConnectionTest {
    private fun urlError(code: Long) = DarwinHttpRequestException(NSError.errorWithDomain(NSURLErrorDomain, code, null))

    @Test
    fun notConnectedToTheInternetIsNoConnection() = assertTrue(urlError(NSURLErrorNotConnectedToInternet).isNoConnection())

    @Test
    fun aWrappedCauseCounts() = assertTrue(
        IllegalStateException("failed", urlError(NSURLErrorNotConnectedToInternet)).isNoConnection(),
    )

    @Test
    fun aTimeoutIsNotNoConnection() = assertFalse(urlError(NSURLErrorTimedOut).isNoConnection())

    @Test
    fun anOrdinaryFailureIsNotNoConnection() = assertFalse(IllegalStateException("XTTV answered 503").isNoConnection())
}
