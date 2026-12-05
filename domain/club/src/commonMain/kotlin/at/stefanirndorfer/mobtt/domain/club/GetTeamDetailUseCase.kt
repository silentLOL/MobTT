package at.stefanirndorfer.mobtt.domain.club

import kotlin.time.Clock

class GetTeamDetailUseCase(
    private val clubRepository: ClubRepository,
    private val teamRepository: TeamRepository,
    private val leagueRepository: LeagueRepository,
    private val fixtureRepository: FixtureRepository,
    private val clock: Clock = Clock.System,
) {
    /**
     * Null when the Team or its Club cannot be resolved. A [forceRefresh] asks XTTV again for the standing, the Fixtures
     * and the lineup and throws when that fails; the Team, its Club and its League come from cached data that rarely changes.
     */
    suspend operator fun invoke(teamId: String, forceRefresh: Boolean = false): TeamDetail? {
        val team = teamRepository.getTeam(teamId) ?: return null
        val club = clubRepository.getClub(team.clubId) ?: return null
        return TeamDetail(
            team = team,
            clubName = club.name,
            league = leagueRepository.getLeague(team.leagueId),
            standing = leagueRepository.getStandings(team.leagueId, forceRefresh).firstOrNull { it.teamId == teamId },
            nextFixture = nextFixtureOf(team, fixtureRepository.getFixtures(teamId, forceRefresh), clock.now()),
            lineup = teamRepository.getLineup(teamId, forceRefresh).sortedByDescending { it.rcPoints ?: Int.MIN_VALUE },
        )
    }
}
