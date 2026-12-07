import Foundation

enum PlayersSheetKind: Equatable {
    case association
    case club
}

/// What a picker sheet lists: the entries already filtered by the sheet's query.
enum PlayersSheetContent: Equatable {
    case loading
    case error
    case entries([DirectoryEntryUi])
}

struct PlayersSheetUi: Equatable {
    let kind: PlayersSheetKind
    let query: String
    let content: PlayersSheetContent
}

struct PlayerRowUi: Identifiable, Equatable {
    let id: String
    let name: String
    let rcPoints: Int?
}

/// The Players of the chosen Club, filtered by the search text.
enum PlayersListUi: Equatable {
    case noClub
    case loading
    case error
    /// XTTV lists no Teams for the Club, so there is no Player list to search.
    case noTeams
    case players([PlayerRowUi])

    var isPlayers: Bool {
        if case .players = self { true } else { false }
    }
}

struct PlayersUiState: Equatable {
    var associationName: String?
    var clubName: String?
    var query = ""
    var list: PlayersListUi = .noClub
    /// False when the flow ends at the Club, so there is no Player list below the two rows.
    var showsPlayers = true
    var sheet: PlayersSheetUi?
    /// Whether the user's pull to refresh is running: the list stays and only the native spinner shows.
    var isRefreshing = false

    var isClubEnabled: Bool { associationName != nil }
}
