/// Why a picker's list is empty although the user asked for it: the device has no internet connection, or the read failed for another reason.
enum DirectoryLoadFailure: Equatable {
    case noConnection
    case unavailable
}
