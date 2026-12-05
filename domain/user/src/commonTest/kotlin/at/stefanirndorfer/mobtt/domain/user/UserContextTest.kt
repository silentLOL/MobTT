package at.stefanirndorfer.mobtt.domain.user

import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

private val wttv = Association("a1", "WTTV", "WTTV")
private val olympic = Club("c1", "TTC Olympic", associationId = "a1")
private val anna = Player("p1", "Anna", clubId = "c1")
private val orphan = Player("p2", "Orphan", clubId = "missing")

private class FakeDirectory :
    PlayerRepository,
    ClubRepository,
    AssociationRepository {
    override suspend fun getPlayer(id: String) = listOf(anna, orphan).firstOrNull { it.id == id }

    override suspend fun getLeaguePlayers(leagueId: String) = listOf(anna, orphan)

    override suspend fun getClub(id: String, forceRefresh: Boolean) = listOf(olympic).firstOrNull { it.id == id }

    override suspend fun searchClubs(query: String) = listOf(olympic)

    override suspend fun getAssociation(id: String) = listOf(wttv).firstOrNull { it.id == id }

    override suspend fun getAssociations() = listOf(wttv)
}

class UserContextTest {
    private val selections = FakeSelectionRepository()
    private val directory = FakeDirectory()
    private val setMyPlayer = SetMyPlayerUseCase(selections, directory)
    private val setMyClub = SetMyClubUseCase(selections)
    private val observe = ObserveUserContextUseCase(selections, directory, directory, directory)

    @Test
    fun hasNoContextBeforeAnythingIsChosen() = runTest {
        assertEquals(UserContext.None, observe().first())
    }

    @Test
    fun choosingMyPlayerDerivesClubAndAssociation() = runTest {
        setMyPlayer("p1")

        assertEquals(UserContext.MyPlayer(anna, olympic, wttv), observe().first())
    }

    @Test
    fun choosingMyClubDerivesAssociation() = runTest {
        setMyClub("c1")

        assertEquals(UserContext.MyClub(olympic, wttv), observe().first())
    }

    @Test
    fun choosingMyClubReplacesMyPlayer() = runTest {
        setMyPlayer("p1")
        setMyClub("c1")

        assertEquals(UserContext.MyClub(olympic, wttv), observe().first())
    }

    @Test
    fun choosingMyPlayerReplacesMyClub() = runTest {
        setMyClub("c1")
        setMyPlayer("p1")

        assertEquals(UserContext.MyPlayer(anna, olympic, wttv), observe().first())
    }

    @Test
    fun unknownPlayerYieldsNoContext() = runTest {
        setMyPlayer("nobody")

        assertEquals(UserContext.None, observe().first())
    }

    @Test
    fun playerWithUnresolvableClubYieldsNoContext() = runTest {
        setMyPlayer("p2")

        assertEquals(UserContext.None, observe().first())
    }

    @Test
    fun unknownClubYieldsNoContext() = runTest {
        setMyClub("nowhere")

        assertEquals(UserContext.None, observe().first())
    }
}
