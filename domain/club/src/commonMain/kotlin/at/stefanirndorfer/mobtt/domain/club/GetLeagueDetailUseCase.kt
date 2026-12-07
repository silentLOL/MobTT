package at.stefanirndorfer.mobtt.domain.club

class GetLeagueDetailUseCase(
    private val leagueRepository: LeagueRepository,
) {
    /**
     * Null when the League cannot be resolved. A [forceRefresh] asks XTTV for the standings again and throws when that
     * fails; the League itself comes from the cached directory, which rarely changes.
     */
    suspend operator fun invoke(leagueId: String, forceRefresh: Boolean = false): LeagueDetail? {
        val league = leagueRepository.getLeague(leagueId) ?: return null
        return LeagueDetail(
            league = league,
            standings = leagueRepository.getStandings(leagueId, forceRefresh).sortedBy { it.position },
        )
    }
}
