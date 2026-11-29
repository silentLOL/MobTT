package at.stefanirndorfer.mobtt.core.network

import java.net.ConnectException
import java.net.NoRouteToHostException
import java.net.UnknownHostException

internal actual fun Throwable.isConnectivityFailure(): Boolean = this is UnknownHostException || this is NoRouteToHostException || this is ConnectException
