import Foundation

struct FixtureScoreUi: Equatable {
    let home: Int
    let away: Int
}

struct FixtureRowUi: Identifiable, Equatable {
    let id: String
    let homeTeamId: String
    let homeTeamName: String
    let awayTeamId: String
    let awayTeamName: String
    let startsAt: Date
    let venue: String?
    /// Nil until the Fixture is finished.
    let score: FixtureScoreUi?
    /// True when the highlighted Team plays in this Fixture.
    var isThisTeam = false
}

/// One row of the League's Player ranking. `rank` is nil for a Player below the League's minimum number of games.
struct PlayerRankingRowUi: Identifiable, Equatable {
    /// The Player and Team together: a Player listed for two Teams of the League has a row for each.
    var id: String { "\(playerId)/\(teamId)" }
    let playerId: String
    let teamId: String
    let name: String
    let rank: Int?
    /// Nil when the Team is missing from the League's standings.
    let teamName: String?
    let matchesWon: Int
    let matchesLost: Int
    let gamesPlayed: Int
}

/// The pages of the League screen, in the order of the tab strip.
enum LeagueDetailTab: CaseIterable, Equatable {
    case fixtures
    case standings
    case ranking
}

/// The two lists of the Fixtures page. A Fixture is played once its result is posted; every other one is upcoming, also when its start time has passed.
enum LeagueFixtureList: CaseIterable, Equatable {
    case upcoming
    case played
}

struct LeagueDetailUi: Equatable {
    let leagueName: String
    let standings: [StandingRowUi]
    /// The League opens on the standings; Fixtures and ranking load the first time their tab is selected.
    var selectedTab = LeagueDetailTab.fixtures
    var fixtures = SectionUiState<[FixtureRowUi]>.loading
    /// The Fixtures can only be narrowed to a Team when one is highlighted.
    var canFilterToTeam = false
    /// A Team highlighted without coming from its own screen is one of My Teams: only the League tab opens a League that way. It is then called "my Team" rather than "this Team".
    var highlightIsMyTeam = false
    var onlyTeamFixtures = false
    /// Whether sharing the League table is switched on.
    var shareEnabled = false
    /// Nil until the user picks a list; it is not saved, so the page always starts from its default.
    var chosenFixtureList: LeagueFixtureList?
    var ranking = SectionUiState<[PlayerRankingRowUi]>.loading
    /// Marks My Player in the ranking.
    var myPlayerId: String?
    /// Whether the user's pull to refresh is running: the content stays and only the native spinner shows.
    var isRefreshing = false

    /// Sharing is on and at least one Team is in the table, so never while loading, failed or empty.
    var canShare: Bool { shareEnabled && !standings.isEmpty }

    func isMyPlayer(_ playerId: String) -> Bool { playerId == myPlayerId }

    /// Whether the Team is the highlighted one, read off the standings that mark it.
    func isThisTeam(_ teamId: String) -> Bool { standings.contains { $0.id == teamId && $0.isThisTeam } }

    /// The user's choice, else Upcoming, or Played when the League has played Fixtures and none left to play.
    var shownFixtureList: LeagueFixtureList {
        if let chosenFixtureList { return chosenFixtureList }
        guard case .loaded(let loaded) = fixtures else { return .upcoming }
        let hasUpcoming = loaded.contains { $0.score == nil }
        return !hasUpcoming && !loaded.isEmpty ? .played : .upcoming
    }

    /// Empty until the Fixtures are loaded. Upcoming is soonest first, played latest first.
    var visibleFixtures: [FixtureRowUi] {
        guard case .loaded(let loaded) = fixtures else { return [] }
        let shown: [FixtureRowUi]
        switch shownFixtureList {
        case .upcoming: shown = loaded.filter { $0.score == nil }.sorted { $0.startsAt < $1.startsAt }
        case .played: shown = loaded.filter { $0.score != nil }.sorted { $0.startsAt > $1.startsAt }
        }
        return onlyTeamFixtures ? shown.filter(\.isThisTeam) : shown
    }
}

enum LeagueDetailUiState: Equatable {
    case loading
    case error
    case content(LeagueDetailUi)
}
