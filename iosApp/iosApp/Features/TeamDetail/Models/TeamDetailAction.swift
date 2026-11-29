enum TeamDetailAction {
    case retryClicked
    case favoriteClicked
    case shareClicked
    case leagueClicked(leagueId: String)
    case playerClicked(playerId: String, name: String)
}

enum TeamDetailEvent {
    case openLeague(leagueId: String, teamId: String)
    case openPlayer(playerId: String)
    /// Opens the share sheet with the Team as a picture and a short text.
    case shareTeam(TeamShare)
}
