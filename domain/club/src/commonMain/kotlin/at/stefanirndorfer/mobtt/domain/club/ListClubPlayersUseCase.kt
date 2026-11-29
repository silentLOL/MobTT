package at.stefanirndorfer.mobtt.domain.club

/** The Players of a Club, or the fact that XTTV lists no Teams for it, which an empty [Listed] does not say. */
sealed interface ClubPlayers {
    /** The Club has no Teams in XTTV, so it has no lineups to read, as with an inactive Spielgemeinschaft entry. */
    data object NoTeams : ClubPlayers

    /** The Club's Players, possibly none when its lineups are empty. */
    data class Listed(val players: List<LineupPlayer>) : ClubPlayers
}

/** XTTV has no Player list per Club, so the Players are those on any of the Club's lineups, once each, ordered by name. */
class ListClubPlayersUseCase(private val teamRepository: TeamRepository) {
    suspend operator fun invoke(clubId: String): ClubPlayers {
        val teams = teamRepository.getTeams(clubId)
        if (teams.isEmpty()) {
            return ClubPlayers.NoTeams
        }
        return ClubPlayers.Listed(
            teams.flatMap { teamRepository.getLineup(it.id) }
                .distinctBy { it.playerId }
                .sortedBy { it.name.lowercase() },
        )
    }
}
