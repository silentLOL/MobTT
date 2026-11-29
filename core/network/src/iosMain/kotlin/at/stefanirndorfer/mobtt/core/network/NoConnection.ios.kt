package at.stefanirndorfer.mobtt.core.network

import io.ktor.client.engine.darwin.DarwinHttpRequestException
import platform.Foundation.NSURLErrorCannotConnectToHost
import platform.Foundation.NSURLErrorCannotFindHost
import platform.Foundation.NSURLErrorDNSLookupFailed
import platform.Foundation.NSURLErrorDataNotAllowed
import platform.Foundation.NSURLErrorDomain
import platform.Foundation.NSURLErrorInternationalRoamingOff
import platform.Foundation.NSURLErrorNetworkConnectionLost
import platform.Foundation.NSURLErrorNotConnectedToInternet

private val NO_CONNECTION_CODES = setOf(
    NSURLErrorNotConnectedToInternet,
    NSURLErrorCannotFindHost,
    NSURLErrorCannotConnectToHost,
    NSURLErrorDNSLookupFailed,
    NSURLErrorNetworkConnectionLost,
    NSURLErrorDataNotAllowed,
    NSURLErrorInternationalRoamingOff,
)

internal actual fun Throwable.isConnectivityFailure(): Boolean = this is DarwinHttpRequestException &&
    origin.domain == NSURLErrorDomain &&
    origin.code in NO_CONNECTION_CODES
