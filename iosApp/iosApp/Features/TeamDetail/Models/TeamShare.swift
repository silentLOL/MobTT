import Foundation

/// What is shared of a Team: its name and Club, and, when it has a League, the League with the Team's place in it,
/// and its next Fixture when one is scheduled. A free week is left out.
struct TeamShare: Equatable {
    let teamName: String
    let clubName: String
    let leagueName: String?
    /// Nil when XTTV has no table row for the Team.
    let standing: StandingUi?
    /// Only ever a scheduled Fixture.
    let nextFixture: NextFixtureUi?
    /// The Team link (ADR-0011), nil while there is no links domain.
    var link: String?
}
