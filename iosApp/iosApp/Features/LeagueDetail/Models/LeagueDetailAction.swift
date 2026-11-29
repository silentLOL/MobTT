enum LeagueDetailAction {
    case retryClicked
    case onlyTeamFixturesToggled(Bool)
    case fixtureListSelected(LeagueFixtureList)
    case teamClicked(teamId: String)
    case fixtureInfoClicked(fixtureId: String)
    case playerClicked(playerId: String)
    case tabSelected(LeagueDetailTab)
}

enum LeagueDetailEvent: Equatable {
    case openTeam(teamId: String)
    case openFixture(fixtureId: String)
    case openPlayer(playerId: String)
}
