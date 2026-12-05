import Foundation

struct StandingRowUi: Identifiable, Equatable {
    let id: String
    let position: Int
    let teamName: String
    let played: Int
    let points: Int
    let isThisTeam: Bool
    /// True when tapping the row opens the Team; false for the Team the user came from.
    var opensTeam = false
}

struct LineupPlayerUi: Identifiable, Equatable {
    let id: String
    let name: String
    /// The Player's RC value; nil when XTTV gives none.
    var rcPoints: Int?
}

/// The League at a glance; opens the League with its full table and Fixtures.
struct TeamLeagueUi: Equatable {
    let id: String
    let name: String
    /// Nil when XTTV has no table row for the Team.
    let standing: StandingUi?
    let nextFixture: NextFixtureUi

    /// The next Fixture when it is scheduled; nil in a free week.
    var scheduledFixture: NextFixtureUi? {
        if case .scheduled = nextFixture { nextFixture } else { nil }
    }
}

struct TeamDetailUi: Equatable {
    let teamName: String
    let clubName: String
    /// Nil when the Team has no League.
    let league: TeamLeagueUi?
    let lineup: [LineupPlayerUi]
    var isFavorite = false
    var shareEnabled = false
    /// Whether the user's pull to refresh is running: the content stays and only the native spinner shows.
    var isRefreshing = false

    var canShare: Bool { shareEnabled }

    /// The Team as it is shared: a free week is left out, as is anything the Team has none of.
    var share: TeamShare {
        TeamShare(teamName: teamName, clubName: clubName, leagueName: league?.name, standing: league?.standing, nextFixture: league?.scheduledFixture)
    }
}

enum TeamDetailUiState: Equatable {
    case loading
    case error
    case content(TeamDetailUi)
}
