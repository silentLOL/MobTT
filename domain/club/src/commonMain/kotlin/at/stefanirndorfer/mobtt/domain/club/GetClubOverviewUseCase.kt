package at.stefanirndorfer.mobtt.domain.club

import kotlin.time.Clock

class GetClubOverviewUseCase(
    private val clubRepository: ClubRepository,
    private val associationRepository: AssociationRepository,
    private val teamRepository: TeamRepository,
    private val leagueRepository: LeagueRepository,
    private val fixtureRepository: FixtureRepository,
    private val clock: Clock = Clock.System,
) {
    /**
     * Null when the Club or its Association cannot be resolved. A [forceRefresh] asks XTTV again for everything the
     * overview shows that can have changed (the Club and its Teams, each Team's lineup, and each League's standings
     * and Fixtures, once per League) and throws when any of it fails. The Association and the Leagues come from the
     * cached directory, which rarely changes.
     */
    suspend operator fun invoke(clubId: String, forceRefresh: Boolean = false): ClubOverview? {
        val club = clubRepository.getClub(clubId, forceRefresh) ?: return null
        val association = associationRepository.getAssociation(club.associationId) ?: return null
        // The Teams are part of the Club's own answer, which a forced read has just stored.
        val clubTeams = teamRepository.getTeams(clubId)
        val lineups = clubTeams.associate { it.id to teamRepository.getLineup(it.id, forceRefresh) }
        if (forceRefresh) {
            // Each League once, however many of the Club's Teams play in it; the reads below then find fresh entries.
            clubTeams.map { it.leagueId }.distinct().forEach {
                leagueRepository.getStandings(it, forceRefresh = true)
                fixtureRepository.getLeagueFixtures(it, forceRefresh = true)
            }
        }
        val teams = clubTeams.map { toOverview(it) }
        val players = lineups.values
            .flatten()
            .distinctBy { it.playerId }
            .sortedWith(compareByDescending<LineupPlayer> { it.rcPoints ?: Int.MIN_VALUE }.thenBy { it.name.lowercase() })
        return ClubOverview(club, association, teams, players)
    }

    private suspend fun toOverview(team: Team): TeamOverview = TeamOverview(
        team = team,
        league = leagueRepository.getLeague(team.leagueId),
        standing = leagueRepository.getStandings(team.leagueId).firstOrNull { it.teamId == team.id },
        nextFixture = nextFixture(team),
    )

    private suspend fun nextFixture(team: Team): NextFixture = nextFixtureOf(team, fixtureRepository.getFixtures(team.id), clock.now())
}
