package at.stefanirndorfer.mobtt.domain.club

import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals

class PlayerSearchScopeTest {
    private val directory = FakeClubData()

    @Test
    fun associationClubsAreOnlyThoseOfThatAssociationByName() = runTest {
        directory.clubs += listOf(Club("c2", "Zebra TTC", "wttv"), Club("c1", "Alpha TTC", "wttv"), Club("c3", "Other TTC", "noettv"))

        assertEquals(listOf("c1", "c2"), ListAssociationClubsUseCase(directory)("wttv").map { it.id })
    }

    @Test
    fun clubPlayersListEveryLineupOnceByName() = runTest {
        directory.teams += listOf(Team("t1", "TTC 1", "c1", "l1"), Team("t2", "TTC 2", "c1", "l1"), Team("t3", "Rival", "c2", "l1"))
        directory.lineups["t1"] = listOf(LineupPlayer("p2", "Zoe Zeller", 1200), LineupPlayer("p1", "anna Gruber", 1500))
        directory.lineups["t2"] = listOf(LineupPlayer("p1", "anna Gruber", 1500))
        directory.lineups["t3"] = listOf(LineupPlayer("p9", "Not Mine"))

        val result = ListClubPlayersUseCase(directory)("c1") as ClubPlayers.Listed

        assertEquals(listOf("p1", "p2"), result.players.map { it.playerId })
    }

    @Test
    fun aClubWithoutTeamsIsToldApartFromOneWithoutPlayers() = runTest {
        directory.teams += Team("t1", "TTC 1", "c2", "l1")

        assertEquals(ClubPlayers.NoTeams, ListClubPlayersUseCase(directory)("c1"))
        assertEquals(ClubPlayers.Listed(emptyList()), ListClubPlayersUseCase(directory)("c2"))
    }

    @Test
    fun aForcedReadAsksXttvAgainForTheTeamsAndEveryLineup() = runTest {
        directory.teams += listOf(Team("t1", "TTC 1", "c1", "l1"), Team("t2", "TTC 2", "c1", "l1"))
        directory.lineups["t1"] = listOf(LineupPlayer("p1", "Anna Gruber"))

        val result = ListClubPlayersUseCase(directory)("c1", forceRefresh = true) as ClubPlayers.Listed

        assertEquals(listOf("p1"), result.players.map { it.playerId })
        assertEquals(listOf("teams:c1", "lineup:t1", "lineup:t2"), directory.forcedReads)
    }

    @Test
    fun aPassiveReadNeverAsksXttvAgain() = runTest {
        directory.teams += Team("t1", "TTC 1", "c1", "l1")

        ListClubPlayersUseCase(directory)("c1")

        assertEquals(emptyList(), directory.forcedReads)
    }
}
