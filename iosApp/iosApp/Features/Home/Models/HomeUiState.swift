enum HomeSelectionUi: Equatable {
    case none
    /// XTTV could not be reached to resolve the choice, so neither the prompt nor a name is shown.
    case unavailable
    case player(name: String, clubName: String, associationName: String, playerId: String)
    case club(name: String, associationName: String, clubId: String)
}

extension HomeSelectionUi {
    var isChosen: Bool {
        switch self {
        case .player, .club: true
        case .none, .unavailable: false
        }
    }
}

enum FavoriteKind: String {
    case player
    case club
    case team

    func key(for entityId: String) -> String { "\(rawValue)-\(entityId)" }
}

struct HomeFavoriteUi: Identifiable, Equatable {
    let kind: FavoriteKind
    let entityId: String
    let name: String
    let detail: String?

    var id: String { kind.key(for: entityId) }
}

/// Entries are marked selected when they are already a Favorite. Clubs are searched; Players are browsed Verband,
/// League, Player, and while [playerDrillDown] is set it replaces the search.
struct FavoritePickerUi: Equatable {
    let query: String
    let clubs: [DirectoryEntryUi]
    var playerDrillDown: PlayerDrillDownUi?
    /// Set when the Club list could not load, so an empty list is not read as "no matches".
    var failure: DirectoryLoadFailure?
}

struct HomeUiState: Equatable {
    /// True until the Selection and Favorites have loaded for the first time.
    var isLoading = false
    var selection: HomeSelectionUi = .none
    var favorites: [HomeFavoriteUi] = []
    var picker: FavoritePickerUi?
    /// True while the hero prompt asks whether to choose a Player or a Club.
    var isChoosingHero = false
    /// Whether the user's pull to refresh is running: the content stays and only the native spinner shows.
    var isRefreshing = false
    /// The Next Fixture line of each card, by card key (a Favorite's `id`; the hero's is its `cardKey`). A card without an entry has no line.
    var lines: [String: HomeLineState] = [:]
}

extension HomeUiState {
    func line(for key: String) -> HomeLineState { lines[key] ?? .hidden }

    var heroLine: HomeLineState { selection.cardKey.map(line(for:)) ?? .hidden }
}

extension HomeSelectionUi {
    /// The key of the hero's card, the same as a Favorite row of that Player or Club would have.
    var cardKey: String? {
        switch self {
        case .player(_, _, _, let playerId): FavoriteKind.player.key(for: playerId)
        case .club(_, _, let clubId): FavoriteKind.club.key(for: clubId)
        case .none, .unavailable: nil
        }
    }
}
