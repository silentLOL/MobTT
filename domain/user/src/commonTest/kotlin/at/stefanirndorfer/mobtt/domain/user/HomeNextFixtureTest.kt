package at.stefanirndorfer.mobtt.domain.user

import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureDetail
import at.stefanirndorfer.mobtt.domain.club.FixtureRepository
import at.stefanirndorfer.mobtt.domain.club.FixtureScore
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.domain.club.League
import at.stefanirndorfer.mobtt.domain.club.LeagueRepository
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.domain.club.Team
import at.stefanirndorfer.mobtt.domain.club.TeamRepository
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

private val now = Instant.fromEpochSeconds(1_800_000_000)

private class FakeData :
    PlayerRepository,
    ClubRepository,
    AssociationRepository,
    TeamRepository,
    LeagueRepository,
    FixtureRepository {
    val club = Club("c1", "TTC Olympic", "a1")
    val teams = listOf(
        Team("t1", "Olympic 1", "c1", "l1"),
        Team("t2", "Olympic 2", "c1", "l1"),
        Team("t3", "Olympic 3", "c1", "l1"),
    )
    val rival = Team("r1", "Rival 1", "c2", "l1")
    val fixtures = mutableListOf<Fixture>()

    /** Team ids whose Fixtures XTTV cannot answer for. */
    val failingTeams = mutableSetOf<String>()
    val forcedFixtureReads = mutableListOf<String>()
    val unforcedFixtureReads = mutableListOf<String>()

    override suspend fun getPlayer(id: String) = Player("p1", "Anna", "c1").takeIf { it.id == id }

    override suspend fun getLeaguePlayers(leagueId: String) = emptyList<Player>()

    override suspend fun getClub(id: String, forceRefresh: Boolean): Club? = club.takeIf { it.id == id }

    override suspend fun searchClubs(query: String) = listOf(club)

    override suspend fun getAssociation(id: String) = Association("a1", "WTTV", "WTTV")

    override suspend fun getAssociations() = listOf(Association("a1", "WTTV", "WTTV"))

    override suspend fun getTeam(id: String, forceRefresh: Boolean) = (teams + rival).firstOrNull { it.id == id }

    val lineups = mutableMapOf<String, List<LineupPlayer>>()

    override suspend fun getLineup(teamId: String, forceRefresh: Boolean) = lineups[teamId].orEmpty()

    override suspend fun getTeams(clubId: String, forceRefresh: Boolean) = teams.filter { it.clubId == clubId }

    override suspend fun getLeague(id: String) = League(id, "Liga")

    override suspend fun getLeagues(associationId: String) = listOf(League("l1", "Liga"))

    override suspend fun getStandings(leagueId: String, forceRefresh: Boolean) = emptyList<Standing>()

    override suspend fun getLeagueFixtures(leagueId: String, forceRefresh: Boolean): List<Fixture> = emptyList()

    override suspend fun getFixtureDetail(fixtureId: String, forceRefresh: Boolean): FixtureDetail? = null

    override suspend fun getFixtures(teamId: String, forceRefresh: Boolean): List<Fixture> {
        if (forceRefresh) {
            forcedFixtureReads += teamId
        } else {
            unforcedFixtureReads += teamId
        }
        if (teamId in failingTeams) {
            throw DataUnavailable("XTTV unreachable")
        }
        return fixtures.filter { it.homeTeamId == teamId || it.awayTeamId == teamId }
    }
}

private class FakeFavorites(initial: Set<Favorite> = emptySet()) : FavoritesRepository {
    val favorites = MutableStateFlow(initial)

    override fun observeFavorites(): Flow<Set<Favorite>> = favorites

    override suspend fun add(favorite: Favorite) {
        favorites.value += favorite
    }

    override suspend fun remove(favorite: Favorite) {
        favorites.value -= favorite
    }
}

class HomeNextFixtureTest {
    private val data = FakeData()
    private val getNextFixture = GetHomeNextFixtureUseCase(data, data, data, data)

    @Test
    fun aTeamCardShowsItsOwnNextFixtureWithoutLabels() = runTest {
        data.fixtures += fixture("later", data.teams[0], startsIn = 9.days)
        data.fixtures += fixture("sooner", data.teams[0], startsIn = 2.days)
        data.fixtures += fixture("other", data.teams[1], startsIn = 1.days)

        val result = getNextFixture(Favorite.Team("t1"))!!

        assertEquals("sooner", result.fixtureId())
        assertNull(result.teamName)
        assertNull(result.clubName)
    }

    @Test
    fun aTeamWithNoFixtureLeftHasAFreeWeek() = runTest {
        data.fixtures += fixture("done", data.teams[0], startsIn = (-3).days, score = FixtureScore(6, 4))

        assertEquals(HomeNextFixture(NextFixture.FreeWeek, null, null), getNextFixture(Favorite.Team("t1")))
    }

    @Test
    fun theNextFixtureIsTheEarliestWithoutAResultEvenWhenItsStartHasPassed() = runTest {
        data.fixtures += fixture("awaitingResult", data.teams[0], startsIn = (-1).days)
        data.fixtures += fixture("later", data.teams[0], startsIn = 4.days)

        assertEquals("awaitingResult", getNextFixture(Favorite.Team("t1"))!!.fixtureId())
    }

    @Test
    fun aClubCardShowsTheEarliestNextFixtureAcrossItsTeamsNamingTheTeam() = runTest {
        data.fixtures += fixture("late", data.teams[0], startsIn = 9.days)
        data.fixtures += fixture("soon", data.teams[1], startsIn = 2.days)
        data.fixtures += fixture("middle", data.teams[2], startsIn = 5.days)

        val result = getNextFixture(Favorite.Club("c1"))!!

        assertEquals("soon", result.fixtureId())
        assertEquals("Olympic 2", result.teamName)
        assertNull(result.clubName)
    }

    @Test
    fun aClubWhoseTeamsAllHaveAFreeWeekHasAFreeWeek() = runTest {
        data.fixtures += fixture("done", data.teams[0], startsIn = (-3).days, score = FixtureScore(6, 4))

        assertEquals(HomeNextFixture(NextFixture.FreeWeek, null, null), getNextFixture(Favorite.Club("c1")))
    }

    @Test
    fun aPlayerCardShowsTheNextFixtureOfTheLowestTeamListingThem() = runTest {
        data.lineups["t1"] = listOf(LineupPlayer("p1", "Anna"))
        data.lineups["t3"] = listOf(LineupPlayer("p1", "Anna"))
        data.fixtures += fixture("first", data.teams[0], startsIn = 1.days)
        data.fixtures += fixture("third", data.teams[2], startsIn = 5.days)

        val result = getNextFixture(Favorite.Player("p1"))!!

        assertEquals("third", result.fixtureId())
        assertEquals("Olympic 3", result.teamName)
        assertNull(result.clubName)
    }

    @Test
    fun aPlayerCardWithoutLineupShowsTheirClubsNextFixtureNamingTheClubAndTheTeam() = runTest {
        data.fixtures += fixture("f", data.teams[2], startsIn = 3.days)

        val result = getNextFixture(Favorite.Player("p1"))!!

        assertEquals("f", result.fixtureId())
        assertEquals("Olympic 3", result.teamName)
        assertEquals("TTC Olympic", result.clubName)
    }

    @Test
    fun aPlayerWhoseClubHasAFreeWeekStillNamesTheClub() = runTest {
        assertEquals(HomeNextFixture(NextFixture.FreeWeek, null, "TTC Olympic"), getNextFixture(Favorite.Player("p1")))
    }

    @Test
    fun aCardThatCanNoLongerBeResolvedHasNoLine() = runTest {
        assertNull(getNextFixture(Favorite.Team("gone")))
        assertNull(getNextFixture(Favorite.Club("gone")))
        assertNull(getNextFixture(Favorite.Player("gone")))
    }

    @Test
    fun unreachableFixturesThrowSoTheScreenCanHideTheLine() = runTest {
        data.failingTeams += "t2"

        assertFailsWith<DataUnavailable> { getNextFixture(Favorite.Club("c1")) }
    }

    @Test
    fun aForcedLookupReadsEveryTeamsFixturesFromXttvAndAnUnforcedOneFromTheCache() = runTest {
        getNextFixture(Favorite.Club("c1"), forceRefresh = true)
        assertEquals(setOf("t1", "t2", "t3"), data.forcedFixtureReads.toSet())
        assertTrue(data.unforcedFixtureReads.isEmpty())

        getNextFixture(Favorite.Team("t1"))
        assertEquals(listOf("t1"), data.unforcedFixtureReads)
    }

    @Test
    fun aForcedLookupFailsWhenAnyOfTheReadsFails() = runTest {
        data.failingTeams += "t3"

        assertFailsWith<DataUnavailable> { getNextFixture(Favorite.Club("c1"), forceRefresh = true) }
    }

    private fun HomeNextFixture.fixtureId() = assertIs<NextFixture.Scheduled>(next).fixture.id

    private fun fixture(id: String, home: Team, startsIn: Duration, score: FixtureScore? = null) = Fixture(
        id = id,
        homeTeamId = home.id,
        homeTeamName = home.name,
        awayTeamId = data.rival.id,
        awayTeamName = data.rival.name,
        startsAt = now + startsIn,
        venue = null,
        status = if (score == null) FixtureStatus.Scheduled else FixtureStatus.Finished(score),
    )
}

class RefreshHomeNextFixturesTest {
    private val data = FakeData()
    private val selection = FakeSelectionRepository()
    private val favorites = FakeFavorites(setOf(Favorite.Team("t1"), Favorite.Club("c1"), Favorite.Player("p1")))
    private val refresh = RefreshHomeUseCase(
        ObserveUserContextUseCase(selection, data, data, data),
        ObserveHomeFavoritesUseCase(ObserveResolvedFavoritesUseCase(favorites, data, data, data, data), selection),
        GetHomeNextFixtureUseCase(data, data, data, data),
    )

    @Test
    fun aRefreshReturnsTheNextFixtureOfTheHeroAndEveryFavoriteReadFromXttv() = runTest {
        selection.saveSelection(UserSelection.MyClub("c1"))
        data.fixtures += Fixture("f1", "t1", "Olympic 1", "r1", "Rival 1", now + 2.days, null, FixtureStatus.Scheduled)

        val content = refresh()

        // My Club is the hero, so its Favorite is not listed again.
        assertEquals(listOf(Favorite.Club("c1"), Favorite.Team("t1"), Favorite.Player("p1")), content.nextFixtures.map { it.card })
        assertTrue(content.nextFixtures.all { it.nextFixture != null })
        assertEquals("f1", assertIs<NextFixture.Scheduled>(content.nextFixtures.first().nextFixture!!.next).fixture.id)
        assertTrue(data.unforcedFixtureReads.isEmpty())
        assertTrue(data.forcedFixtureReads.isNotEmpty())
    }

    @Test
    fun aRefreshWithoutAHeroHasNoHeroCard() = runTest {
        val content = refresh()

        assertEquals(listOf(Favorite.Club("c1"), Favorite.Team("t1"), Favorite.Player("p1")).toSet(), content.nextFixtures.map { it.card }.toSet())
    }

    @Test
    fun aRefreshIsAllOrNothingWhenOneNextFixtureCannotBeRead() = runTest {
        selection.saveSelection(UserSelection.MyClub("c1"))
        data.failingTeams += "t2"

        assertFailsWith<DataUnavailable> { refresh() }
    }
}
