package at.stefanirndorfer.mobtt.domain.club

interface TeamRepository {
    suspend fun getTeam(id: String): Team?

    suspend fun getTeams(clubId: String): List<Team>

    /**
     * PROVISIONAL: the XTTV lineup shape is undocumented. Empty when the Team has no Players listed. A [forceRefresh]
     * asks XTTV again and throws when that fails; [getTeam] reads the same answer.
     */
    suspend fun getLineup(teamId: String, forceRefresh: Boolean = false): List<LineupPlayer>
}
