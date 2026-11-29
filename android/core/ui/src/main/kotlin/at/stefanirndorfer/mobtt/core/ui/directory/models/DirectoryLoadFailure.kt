package at.stefanirndorfer.mobtt.core.ui.directory.models

import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.NoConnection

/** Why a picker's list is empty although the user asked for it: the device has no internet connection, or the read failed for another reason. */
enum class DirectoryLoadFailure { NoConnection, Unavailable }

fun DataUnavailable.toLoadFailure(): DirectoryLoadFailure = when (this) {
    is NoConnection -> DirectoryLoadFailure.NoConnection
    else -> DirectoryLoadFailure.Unavailable
}
