package at.stefanirndorfer.mobtt.domain.club

/** XTTV could not be reached or its answer was unusable, and nothing cached could stand in for it. */
open class DataUnavailable(message: String, cause: Throwable? = null) : Exception(message, cause)

/** A [DataUnavailable] whose cause is the device having no internet connection, as opposed to a timeout or a server error. */
class NoConnection(message: String, cause: Throwable? = null) : DataUnavailable(message, cause)
