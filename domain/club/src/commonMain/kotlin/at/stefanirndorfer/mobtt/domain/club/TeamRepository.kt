package at.stefanirndorfer.mobtt.domain.club

interface TeamRepository {
    /**
     * A [forceRefresh] asks XTTV again and throws when that fails. The lineup comes from the same answer, so
     * [getLineup] reads what a forced read just stored.
     */
    suspend fun getTeam(id: String, forceRefresh: Boolean = false): Team?

    suspend fun getTeams(clubId: String, forceRefresh: Boolean = false): List<Team>

    /**
     * PROVISIONAL: the XTTV lineup shape is undocumented. Empty when the Team has no Players listed. A [forceRefresh]
     * asks XTTV again and throws when that fails; [getTeam] reads the same answer.
     */
    suspend fun getLineup(teamId: String, forceRefresh: Boolean = false): List<LineupPlayer>
}
