package at.stefanirndorfer.mobtt.domain.user

import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureDetail
import at.stefanirndorfer.mobtt.domain.club.FixtureRepository
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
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

private val wttv = Association("a1", "WTTV", "WTTV")
private val olympic = Club("c1", "TTC Olympic", "a1")
private val nussdorf = Club("c2", "Nussdorf TTC", "a1")
private val anna = Player("p1", "Anna", "c1")
private val olympic1 = Team("t1", "Olympic 1", "c1", "l1")

/** Records which reads asked XTTV again. */
private class RefreshDirectory :
    PlayerRepository,
    ClubRepository,
    AssociationRepository,
    TeamRepository,
    FixtureRepository {
    var unavailable = false
    val forcedClubs = mutableListOf<String>()
    val forcedTeams = mutableListOf<String>()

    private fun check() {
        if (unavailable) {
            throw DataUnavailable("XTTV unreachable")
        }
    }

    override suspend fun getPlayer(id: String) = anna.takeIf { it.id == id }

    override suspend fun getLeaguePlayers(leagueId: String) = listOf(anna)

    override suspend fun getClub(id: String, forceRefresh: Boolean): Club? {
        if (forceRefresh) {
            forcedClubs += id
        }
        check()
        return listOf(olympic, nussdorf).firstOrNull { it.id == id }
    }

    override suspend fun searchClubs(query: String) = listOf(olympic, nussdorf)

    override suspend fun getAssociation(id: String) = wttv.takeIf { it.id == id }

    override suspend fun getAssociations() = listOf(wttv)

    override suspend fun getTeam(id: String, forceRefresh: Boolean): Team? {
        if (forceRefresh) {
            forcedTeams += id
        }
        check()
        return olympic1.takeIf { it.id == id }
    }

    override suspend fun getTeams(clubId: String, forceRefresh: Boolean) = listOf(olympic1)

    override suspend fun getLineup(teamId: String, forceRefresh: Boolean) = emptyList<LineupPlayer>()

    override suspend fun getFixtures(teamId: String, forceRefresh: Boolean) = emptyList<Fixture>()

    override suspend fun getLeagueFixtures(leagueId: String, forceRefresh: Boolean) = emptyList<Fixture>()

    override suspend fun getFixtureDetail(fixtureId: String, forceRefresh: Boolean): FixtureDetail? = null
}

private class RefreshFavorites(initial: Set<Favorite>) : FavoritesRepository {
    val favorites = MutableStateFlow(initial)

    override fun observeFavorites(): Flow<Set<Favorite>> = favorites

    override suspend fun add(favorite: Favorite) {
        favorites.value += favorite
    }

    override suspend fun remove(favorite: Favorite) {
        favorites.value -= favorite
    }
}

class RefreshHomeTest {
    private val directory = RefreshDirectory()
    private val selection = FakeSelectionRepository()
    private val favorites = RefreshFavorites(setOf(Favorite.Club("c2"), Favorite.Team("t1"), Favorite.Player("p1")))
    private val refresh = RefreshHomeUseCase(
        ObserveUserContextUseCase(selection, directory, directory, directory),
        ObserveHomeFavoritesUseCase(ObserveResolvedFavoritesUseCase(favorites, directory, directory, directory, directory), selection),
        GetHomeNextFixtureUseCase(directory, directory, directory, directory),
    )

    @Test
    fun aRefreshAsksXttvAgainForTheHeroAndEveryFavoriteClubAndTeam() = runTest {
        selection.saveSelection(UserSelection.MyClub("c1"))

        val content = refresh()

        assertEquals(UserContext.MyClub(olympic, wttv), content.userContext)
        assertEquals(listOf("Nussdorf TTC", "Olympic 1", "Anna"), content.favorites.map { it.name })
        assertEquals(listOf("c1", "c2", "c1", "c1"), directory.forcedClubs)
        assertEquals(listOf("t1"), directory.forcedTeams)
        // The Next Fixture lookups then read the Clubs and Teams they name from the entries just stored; their Fixtures are forced.
    }

    @Test
    fun aFailedReadThrowsInsteadOfAnsweringWhatIsLeft() = runTest {
        selection.saveSelection(UserSelection.MyClub("c1"))
        directory.unavailable = true

        assertFailsWith<DataUnavailable> { refresh() }
    }

    @Test
    fun withoutAHeroNothingIsReadForIt() = runTest {
        val content = refresh()

        assertEquals(UserContext.None, content.userContext)
        assertEquals(listOf("c2", "c1", "c1"), directory.forcedClubs)
    }
}
