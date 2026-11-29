package at.stefanirndorfer.mobtt.core.network

/**
 * Whether this failure, or anything it was caused by, says the device has no internet connection: no route, no DNS,
 * or a connection that could not be made. A timeout and a server error do not count.
 */
fun Throwable.isNoConnection(): Boolean = generateSequence(this) { it.cause }.take(MAX_CAUSE_DEPTH).any { it.isConnectivityFailure() }

private const val MAX_CAUSE_DEPTH = 8

internal expect fun Throwable.isConnectivityFailure(): Boolean
