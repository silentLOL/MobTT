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
    /** A [forceRefresh] asks XTTV again for the Club's Teams and every lineup, and throws when any of them fails. */
    suspend operator fun invoke(clubId: String, forceRefresh: Boolean = false): ClubPlayers {
        val teams = teamRepository.getTeams(clubId, forceRefresh)
        if (teams.isEmpty()) {
            return ClubPlayers.NoTeams
        }
        return ClubPlayers.Listed(
            teams.flatMap { teamRepository.getLineup(it.id, forceRefresh) }
                .distinctBy { it.playerId }
                .sortedBy { it.name.lowercase() },
        )
    }
}
