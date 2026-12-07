package at.stefanirndorfer.mobtt.domain.club

class FakeClubData :
    ClubRepository,
    AssociationRepository,
    TeamRepository,
    LeagueRepository,
    FixtureRepository {
    val clubs = mutableListOf<Club>()
    val associations = mutableListOf<Association>()
    val teams = mutableListOf<Team>()
    val leagues = mutableListOf<League>()
    val standings = mutableMapOf<String, List<Standing>>()
    val lineups = mutableMapOf<String, List<LineupPlayer>>()
    val fixtures = mutableListOf<Fixture>()

    /** The reads that asked XTTV again, as `kind:id`, in order. */
    val forcedReads = mutableListOf<String>()

    override suspend fun getClub(id: String, forceRefresh: Boolean): Club? {
        if (forceRefresh) {
            forcedReads += "club:$id"
        }
        return clubs.firstOrNull { it.id == id }
    }

    override suspend fun searchClubs(query: String): List<Club> = clubs.filter { it.name.contains(query, ignoreCase = true) }

    override suspend fun getAssociation(id: String): Association? = associations.firstOrNull { it.id == id }

    override suspend fun getAssociations(): List<Association> = associations

    override suspend fun getTeam(id: String, forceRefresh: Boolean): Team? = teams.firstOrNull { it.id == id }

    override suspend fun getLineup(teamId: String, forceRefresh: Boolean): List<LineupPlayer> {
        if (forceRefresh) {
            forcedReads += "lineup:$teamId"
        }
        return lineups[teamId].orEmpty()
    }

    override suspend fun getTeams(clubId: String, forceRefresh: Boolean): List<Team> {
        if (forceRefresh) {
            forcedReads += "teams:$clubId"
        }
        return teams.filter { it.clubId == clubId }
    }

    override suspend fun getLeague(id: String): League? = leagues.firstOrNull { it.id == id }

    override suspend fun getLeagues(associationId: String): List<League> = leagues

    override suspend fun getStandings(leagueId: String, forceRefresh: Boolean): List<Standing> {
        if (forceRefresh) {
            forcedReads += "standings:$leagueId"
        }
        return standings[leagueId].orEmpty()
    }

    val fixtureDetails = mutableMapOf<String, FixtureDetail>()

    override suspend fun getFixtureDetail(fixtureId: String, forceRefresh: Boolean): FixtureDetail? = fixtureDetails[fixtureId]

    override suspend fun getLeagueFixtures(leagueId: String, forceRefresh: Boolean): List<Fixture> {
        if (forceRefresh) {
            forcedReads += "fixtures:$leagueId"
        }
        val teamIds = teams.filter { it.leagueId == leagueId }.map { it.id }.toSet()
        return fixtures.filter { it.homeTeamId in teamIds }
    }

    override suspend fun getFixtures(teamId: String, forceRefresh: Boolean): List<Fixture> = fixtures.filter {
        it.homeTeamId == teamId || it.awayTeamId == teamId
    }
}
