import Observation
import Shared

/// Why a picker's list is empty although the user asked for it: the device has no internet connection, or the read failed for another reason.
enum DirectoryLoadFailure: Equatable {
    case noConnection
    case unavailable
}

/// What a picker's read gave: the entries, or why there are none. Either failure shows as an empty list, as for the
/// other pickers; a missing internet connection is told apart so the screen can say so.
enum DirectoryLoad<Item> {
    case loaded([Item])
    case noConnection
    case failed

    var items: [Item] {
        if case .loaded(let items) = self { items } else { [] }
    }

    var isNoConnection: Bool {
        if case .noConnection = self { true } else { false }
    }

    var failure: DirectoryLoadFailure? {
        switch self {
        case .loaded: nil
        case .noConnection: .noConnection
        case .failed: .unavailable
        }
    }

    /// Reads through one of `KoinHelper`'s `DataResult` wrappers.
    static func read(_ load: () async throws -> DataResult) async -> DirectoryLoad<Item> {
        guard let result = try? await load() else { return .failed }
        switch onEnum(of: result) {
        case .success(let success): return (success.value as? [Item]).map { .loaded($0) } ?? .failed
        case .unavailable: return .failed
        case .noConnection: return .noConnection
        }
    }
}

struct PlayerDrillDownLoaders {
    let associations: () async -> DirectoryLoad<Association>
    let leagues: (_ associationId: String) async -> DirectoryLoad<League>
    let players: (_ leagueId: String) async -> DirectoryLoad<PlayerSearchResult>

    static let live = PlayerDrillDownLoaders(
        associations: { await .read { try await KoinHelper.shared.listAssociations() } },
        leagues: { id in await .read { try await KoinHelper.shared.listLeagues(associationId: id) } },
        players: { id in await .read { try await KoinHelper.shared.listLeaguePlayers(leagueId: id) } }
    )
}

/// What tapping an entry did: went a step deeper, or picked the Player with this id.
enum PlayerDrillDownSelection: Equatable {
    case descended
    case player(id: String)
    case ignored
}

/// XTTV cannot search Players by name, so they are found Verband, then League, then Player. Each step's list is
/// read once, when the step is entered; typing only filters it on the device.
@MainActor
@Observable
final class PlayerDrillDown {
    private struct Choice {
        let id: String
        let name: String
    }

    private var association: Choice?
    private var league: Choice?
    private var loaded: [DirectoryEntryUi] = []
    private(set) var query = ""
    /// Why the current step's list is empty, when it could not load.
    private(set) var failure: DirectoryLoadFailure?
    @ObservationIgnored private var loadTask: Task<Void, Never>?
    @ObservationIgnored private let loaders: PlayerDrillDownLoaders
    /// Runs when a step could not load because the device has no internet connection.
    @ObservationIgnored var onNoConnection: () -> Void = {}

    init(loaders: PlayerDrillDownLoaders) {
        self.loaders = loaders
    }

    var step: PlayerDrillDownStep {
        if league != nil { .player } else if association != nil { .league } else { .association }
    }

    /// [isSelected] marks the Player that is already chosen; Verbände and Leagues are never selected.
    func ui(isSelected: (String) -> Bool = { _ in false }) -> PlayerDrillDownUi {
        let matching = loaded.filter { query.isEmpty || $0.title.localizedCaseInsensitiveContains(query) }
        let entries = step == .player
            ? matching.map { DirectoryEntryUi(id: $0.id, title: $0.title, subtitle: $0.subtitle, selected: isSelected($0.id)) }
            : matching
        return PlayerDrillDownUi(step: step, contextName: (league ?? association)?.name, query: query, entries: entries, failure: failure)
    }

    func start() {
        association = nil
        league = nil
        enterStep()
    }

    func setQuery(_ query: String) {
        self.query = query
    }

    func select(_ id: String) -> PlayerDrillDownSelection {
        guard let entry = loaded.first(where: { $0.id == id }) else { return .ignored }
        switch step {
        case .association:
            association = Choice(id: entry.id, name: entry.title)
        case .league:
            league = Choice(id: entry.id, name: entry.title)
        case .player:
            return .player(id: entry.id)
        }
        enterStep()
        return .descended
    }

    /// Goes one step back; false when already at the first step, so the caller closes the picker.
    func back() -> Bool {
        switch step {
        case .association:
            return false
        case .league:
            association = nil
        case .player:
            league = nil
        }
        enterStep()
        return true
    }

    func cancel() {
        loadTask?.cancel()
    }

    private func enterStep() {
        loadTask?.cancel()
        query = ""
        loaded = []
        failure = nil
        let loaders = loaders
        let step = step
        let association = association
        let league = league
        loadTask = Task {
            let entries: [DirectoryEntryUi]
            var failure: DirectoryLoadFailure?
            switch step {
            case .association:
                let load = await loaders.associations()
                failure = load.failure
                entries = load.items.map { DirectoryEntryUi(id: $0.id, title: $0.name, subtitle: nil, selected: false) }
            case .league:
                let load = await loaders.leagues(association?.id ?? "")
                failure = load.failure
                entries = load.items.map { DirectoryEntryUi(id: $0.id, title: $0.name, subtitle: nil, selected: false) }
            case .player:
                let load = await loaders.players(league?.id ?? "")
                failure = load.failure
                entries = load.items.map {
                    DirectoryEntryUi(id: $0.player.id, title: $0.player.name, subtitle: $0.clubName, selected: false)
                }
            }
            guard !Task.isCancelled else { return }
            loaded = entries
            self.failure = failure
            if failure == .noConnection {
                onNoConnection()
            }
        }
    }
}
