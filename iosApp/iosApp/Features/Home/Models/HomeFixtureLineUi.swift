import Shared

/// The Next Fixture of one Home card. A Club card names the Team that plays, a Player card also names the Club.
struct HomeFixtureLineUi: Equatable {
    let next: NextFixtureUi
    /// Set when the Fixture is scheduled; a free week has none and is not a control.
    let fixtureId: String?
    let teamName: String?
    let clubName: String?
}

/// Where a card's line is: still loading, there, or hidden (the card has none, or its load failed).
enum HomeLineState: Equatable {
    case loading
    case loaded(HomeFixtureLineUi)
    case hidden
}

extension HomeNextFixture {
    func toLineUi() -> HomeFixtureLineUi {
        let fixtureId: String? = switch onEnum(of: next) {
        case .scheduled(let scheduled): scheduled.fixture.id
        case .freeWeek: nil
        }
        return HomeFixtureLineUi(next: next.toUi(), fixtureId: fixtureId, teamName: teamName, clubName: clubName)
    }
}
