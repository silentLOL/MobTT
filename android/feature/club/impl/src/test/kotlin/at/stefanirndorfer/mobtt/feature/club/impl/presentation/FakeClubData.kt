package at.stefanirndorfer.mobtt.feature.club.impl.presentation

import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureDetail
import at.stefanirndorfer.mobtt.domain.club.FixtureRepository
import at.stefanirndorfer.mobtt.domain.club.League
import at.stefanirndorfer.mobtt.domain.club.LeagueRepository
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.NoConnection
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.domain.club.Team
import at.stefanirndorfer.mobtt.domain.club.TeamRepository
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import at.stefanirndorfer.mobtt.domain.player.RankedPlayer
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.FavoritesRepository
import at.stefanirndorfer.mobtt.domain.user.UserSelection
import at.stefanirndorfer.mobtt.domain.user.UserSelectionRepository
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

/** XTTV stand-in: every read throws [DataUnavailable] while [unavailable] is set. */
class FakeClubData :
    ClubRepository,
    AssociationRepository,
    TeamRepository,
    LeagueRepository,
    FixtureRepository,
    PlayerRepository,
    UserSelectionRepository,
    FavoritesRepository {
    var unavailable = false

    /** With [unavailable] set, the failure is the device having no internet connection. */
    var offline = false

    private fun unreachable(): DataUnavailable = when {
        offline -> NoConnection("No connection")
        else -> DataUnavailable("XTTV unreachable")
    }
    val saved = mutableListOf<UserSelection>()
    var leagueFixtures = emptyList<Fixture>()
    var fixtureDetail: FixtureDetail? = null
    val favorites = MutableStateFlow<Set<Favorite>>(emptySet())
    var teams = listOf(Team("t1", "Olympic 1", "c1", "l1"))
    var standings = emptyList<Standing>()
    var lineups = emptyMap<String, List<LineupPlayer>>()
    var players = emptyList<Player>()
    var ranking = emptyList<RankedPlayer>()
    var rankingUnavailable = false
    var teamsUnavailable = false
    var fixturesUnavailable = false
    var leagueFixtureReads = 0
    var rankingReads = 0

    /** How many reads asked for fresh data, standings included. */
    var forcedReads = 0

    /** While set, a read of the standings waits for it: [standingsGate] for every read, [forcedStandingsGate] for forced ones. */
    var standingsGate: CompletableDeferred<Unit>? = null
    var forcedStandingsGate: CompletableDeferred<Unit>? = null

    /** While set, a read of the Fixture's detail waits for it: [fixtureDetailGate] for every read, [forcedFixtureDetailGate] for forced ones. */
    var fixtureDetailGate: CompletableDeferred<Unit>? = null
    var forcedFixtureDetailGate: CompletableDeferred<Unit>? = null

    /** While set, a forced read of the Club waits for it. */
    var forcedClubGate: CompletableDeferred<Unit>? = null

    /** While set, the ranking waits for it, so a test can watch the League before the ranking arrives. */
    var rankingGate: CompletableDeferred<Unit>? = null
    val selection = MutableStateFlow<UserSelection>(UserSelection.None)

    var club = Club("c1", "TTC Olympic", "a1")

    private fun <T> read(value: T): T {
        if (unavailable) {
            throw unreachable()
        }
        return value
    }

    override suspend fun getClub(id: String, forceRefresh: Boolean): Club? {
        if (forceRefresh) {
            forcedReads++
            forcedClubGate?.await()
        }
        return read(club.takeIf { it.id == id })
    }

    override suspend fun searchClubs(query: String): List<Club> = read(listOf(club))

    override suspend fun getAssociation(id: String): Association? = read(Association("a1", "WTTV", "WTTV"))

    override suspend fun getAssociations(): List<Association> = read(listOf(Association("a1", "WTTV", "WTTV")))

    override suspend fun getTeam(id: String, forceRefresh: Boolean): Team? = read(teams.firstOrNull { it.id == id })

    override suspend fun getTeams(clubId: String, forceRefresh: Boolean): List<Team> {
        if (forceRefresh) {
            forcedReads++
        }
        if (teamsUnavailable) {
            throw unreachable()
        }
        return read(teams)
    }

    override suspend fun getLineup(teamId: String, forceRefresh: Boolean): List<LineupPlayer> {
        if (forceRefresh) {
            forcedReads++
        }
        return read(lineups[teamId].orEmpty())
    }

    override suspend fun getLeague(id: String): League? = read(League(id, "Liga"))

    override suspend fun getLeagues(associationId: String): List<League> = read(listOf(League("l1", "Liga")))

    override suspend fun getStandings(leagueId: String, forceRefresh: Boolean): List<Standing> {
        standingsGate?.await()
        if (forceRefresh) {
            forcedReads++
            forcedStandingsGate?.await()
        }
        return read(standings)
    }

    override suspend fun getFixtures(teamId: String, forceRefresh: Boolean): List<Fixture> {
        if (forceRefresh) {
            forcedReads++
        }
        return read(emptyList())
    }

    override suspend fun getLeagueFixtures(leagueId: String, forceRefresh: Boolean): List<Fixture> {
        leagueFixtureReads++
        if (forceRefresh) {
            forcedReads++
        }
        if (fixturesUnavailable) {
            throw unreachable()
        }
        return read(leagueFixtures)
    }

    override suspend fun getFixtureDetail(fixtureId: String, forceRefresh: Boolean): FixtureDetail? {
        fixtureDetailGate?.await()
        if (forceRefresh) {
            forcedReads++
            forcedFixtureDetailGate?.await()
        }
        return read(fixtureDetail)
    }

    override suspend fun getPlayer(id: String): Player? = players.firstOrNull { it.id == id }

    /** Players saved so their screen can resolve them, in order. */
    val remembered = mutableListOf<Player>()

    override suspend fun remember(player: Player) {
        remembered += player
    }

    override suspend fun getLeaguePlayers(leagueId: String): List<Player> = emptyList()

    override suspend fun getPlayerRanking(leagueId: String, forceRefresh: Boolean): List<RankedPlayer> {
        rankingReads++
        if (forceRefresh) {
            forcedReads++
        }
        rankingGate?.await()
        if (rankingUnavailable) {
            throw unreachable()
        }
        return read(ranking)
    }

    override fun observeSelection(): Flow<UserSelection> = selection

    override suspend fun saveSelection(selection: UserSelection) {
        saved += selection
    }

    override fun observeFavorites(): Flow<Set<Favorite>> = favorites

    override suspend fun add(favorite: Favorite) = favorites.update { it + favorite }

    override suspend fun remove(favorite: Favorite) = favorites.update { it - favorite }
}
