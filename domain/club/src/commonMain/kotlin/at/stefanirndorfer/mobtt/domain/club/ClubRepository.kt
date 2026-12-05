package at.stefanirndorfer.mobtt.domain.club

interface ClubRepository {
    /**
     * A [forceRefresh] asks XTTV again and throws when that fails. The Club's Teams come from the same answer, so
     * [TeamRepository.getTeams] reads what a forced read just stored.
     */
    suspend fun getClub(id: String, forceRefresh: Boolean = false): Club?

    /** A blank [query] lists everything; otherwise matches on Club name. */
    suspend fun searchClubs(query: String): List<Club>

    /** The Clubs of one Association, in the repository's order. */
    suspend fun getAssociationClubs(associationId: String): List<Club> = searchClubs("").filter { it.associationId == associationId }
}
