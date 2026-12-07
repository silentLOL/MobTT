package at.stefanirndorfer.mobtt.core.xttv

import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.LineupPlayer
import at.stefanirndorfer.mobtt.domain.club.Team
import kotlinx.coroutines.test.runTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertNull
import kotlin.time.Duration.Companion.hours
import kotlin.time.Duration.Companion.minutes
import kotlin.time.TestTimeSource

class XttvTeamRepositoryTest {
    private val xttv = FakeXttv(
        mapOf(
            XttvSamples.CLUB_140_URL to XttvSamples.CLUB_140,
            XttvSamples.CLUB_141_URL to XttvSamples.CLUB_141_WITHOUT_TEAMS,
            XttvSamples.CLUB_360_URL to XttvSamples.CLUB_360_EMPTY_TEAM_LIST,
            XttvSamples.TEAM_501_URL to XttvSamples.TEAM_501,
            XttvSamples.UNKNOWN_TEAM_URL to XttvSamples.UNKNOWN_TEAM,
        ),
    )
    private val timeSource = TestTimeSource()
    private val api = XttvApi(xttv.client, timeSource)
    private val repository get() = XttvTeamRepository(api, XttvSamples.HOST)

    @Test
    fun aClubsTeamsMapToTheirClubAndLeagueAndEachTeamListsOnce() = runTest {
        assertEquals(
            listOf(Team("501", "LINZ AG Froschberg 1", "140", "70"), Team("502", "Linz-Froschberg AG 2", "140", "71")),
            repository.getTeams("140"),
        )
    }

    @Test
    fun aClubWithNoTeamsIsAnEmptyListNotAnError() = runTest {
        assertEquals(emptyList(), repository.getTeams("141"))
    }

    @Test
    fun aSpielgemeinschaftEntryWithAnEmptyTeamListHasNoTeams() = runTest {
        assertEquals(emptyList(), repository.getTeams("360"))
    }

    @Test
    fun aTeamIsLookedUpByIdAndItsPlayersAreIgnored() = runTest {
        assertEquals(Team("501", "LINZ AG Froschberg 1", "140", "70"), repository.getTeam("501"))
    }

    @Test
    fun idsXttvCannotKnowGiveNothingAndAskXttvForNothing() = runTest {
        assertNull(repository.getTeam("olympic-1"))
        assertEquals(emptyList(), repository.getTeams("olympic"))
        assertEquals(emptyList(), xttv.requests)
    }

    @Test
    fun anUnknownTeamIsNull() = runTest {
        assertNull(repository.getTeam("999"))
    }

    @Test
    fun repeatedLookupsAreServedFromTheCache() = runTest {
        repository.getTeam("501")
        repository.getTeam("501")

        assertEquals(1, xttv.requests.size)
    }

    @Test
    fun aFailedRequestThrowsDataUnavailable() = runTest {
        xttv.failing = true

        assertFailsWith<DataUnavailable> { repository.getTeam("501") }
        assertFailsWith<DataUnavailable> { repository.getTeams("140") }
    }

    @Test
    fun theLineupIsThePlayersTheTeamDetailsList() = runTest {
        assertEquals(listOf(LineupPlayer("60473", "Phatsaraphon Wonglakhon", rcPoints = 1992, ageGroup = "U171")), repository.getLineup("501"))
    }

    @Test
    fun aFailedRefreshServesTheStaleTeams() = runTest {
        val team = repository.getTeam("501")
        val teams = repository.getTeams("140")
        xttv.failing = true
        timeSource += 1.hours + 1.minutes

        assertEquals(team, repository.getTeam("501"))
        assertEquals(teams, repository.getTeams("140"))
    }

    @Test
    fun aForcedTeamListAndLineupAskXttvAgainAndAFailedOneThrowsInsteadOfServingStale() = runTest {
        repository.getTeams("140")
        repository.getLineup("501")
        repository.getTeams("140", forceRefresh = true)
        repository.getLineup("501", forceRefresh = true)

        assertEquals(listOf(XttvSamples.CLUB_140_URL, XttvSamples.TEAM_501_URL, XttvSamples.CLUB_140_URL, XttvSamples.TEAM_501_URL), xttv.requests)

        xttv.failing = true

        assertFailsWith<DataUnavailable> { repository.getTeams("140", forceRefresh = true) }
        assertFailsWith<DataUnavailable> { repository.getLineup("501", forceRefresh = true) }
    }

    @Test
    fun aForcedTeamAsksXttvAgainAndAFailedOneThrowsInsteadOfServingStale() = runTest {
        repository.getTeam("501")
        repository.getTeam("501", forceRefresh = true)

        assertEquals(listOf(XttvSamples.TEAM_501_URL, XttvSamples.TEAM_501_URL), xttv.requests)

        xttv.failing = true

        assertFailsWith<DataUnavailable> { repository.getTeam("501", forceRefresh = true) }
    }
}
