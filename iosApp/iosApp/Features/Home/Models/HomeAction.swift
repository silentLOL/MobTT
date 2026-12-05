enum HomeAction {
    case chooseClicked
    case choosePlayerClicked
    case chooseClubClicked
    case chooseDismissed
    case addFavoriteClicked
    case heroPlayerClicked(id: String)
    case heroClubClicked(id: String)
    case favoriteClubClicked(id: String)
    case favoriteTeamClicked(id: String)
    case favoritePlayerClicked(id: String)
    case nextFixtureClicked(fixtureId: String)
}

enum HomeEvent {
    /// The user wants to choose My Player: open the Players flow in its choosing mode.
    case chooseMyPlayer
    /// The user wants to choose My Club: open the Association, Club flow.
    case chooseMyClub
    /// The user wants to add a Favorite: open the Players flow in its favorite mode.
    case chooseFavorite
    case openClub(clubId: String)
    case openTeam(teamId: String)
    case openPlayer(playerId: String)
    case openFixture(fixtureId: String)
}
