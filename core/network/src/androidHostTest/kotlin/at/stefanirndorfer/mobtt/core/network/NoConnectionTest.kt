package at.stefanirndorfer.mobtt.core.network

import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.test.Test
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class NoConnectionTest {
    @Test
    fun unresolvedHostIsNoConnection() = assertTrue(UnknownHostException("xttv.example").isNoConnection())

    @Test
    fun refusedConnectionIsNoConnection() = assertTrue(ConnectException("Failed to connect").isNoConnection())

    @Test
    fun noRouteIsNoConnection() = assertTrue(NoRouteToHostException("No route to host").isNoConnection())

    @Test
    fun aWrappedCauseCounts() = assertTrue(IllegalStateException("failed", UnknownHostException("xttv.example")).isNoConnection())

    @Test
    fun aTimeoutIsNotNoConnection() = assertFalse(SocketTimeoutException("timeout").isNoConnection())

    @Test
    fun anOrdinaryFailureIsNotNoConnection() = assertFalse(IllegalStateException("XTTV answered 503").isNoConnection())
}
