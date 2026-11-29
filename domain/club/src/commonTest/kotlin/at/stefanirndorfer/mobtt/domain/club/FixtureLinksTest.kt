package at.stefanirndorfer.mobtt.domain.club

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FixtureLinksTest {
    private val links = FixtureLinks(host = "links.mobtt.example", sharingEnabled = true)

    @Test
    fun aFixtureLinkPointsAtTheFixtureOnTheLinksHost() {
        assertEquals("https://links.mobtt.example/f/464821", links.linkTo("464821"))
    }

    @Test
    fun aFixtureLinkReadsBackAsItsFixture() {
        assertEquals("464821", links.fixtureIdOf("https://links.mobtt.example/f/464821"))
    }

    @Test
    fun aMessengerSuffixDoesNotHideTheFixture() {
        assertEquals("464821", links.fixtureIdOf("https://links.mobtt.example/f/464821/"))
        assertEquals("464821", links.fixtureIdOf("https://links.mobtt.example/f/464821?utm_source=whatsapp"))
        assertEquals("464821", links.fixtureIdOf("HTTPS://Links.MobTT.example/f/464821#top"))
    }

    @Test
    fun anythingElseIsNotAFixtureLink() {
        listOf(
            "https://other.example/f/464821",
            "https://links.mobtt.example.evil.example/f/464821",
            "http://links.mobtt.example/f/464821",
            "https://links.mobtt.example/t/8846",
            "https://links.mobtt.example/f/",
            "https://links.mobtt.example/f",
            "https://links.mobtt.example/f/464821/matches",
            "https://links.mobtt.example/F/464821",
            "https://links.mobtt.example/",
            "mobtt://f/464821",
            "",
        ).forEach { assertNull(links.fixtureIdOf(it), it) }
    }

    @Test
    fun withoutALinksDomainThereIsNoLinkAndNothingReadsAsOne() {
        val unregistered = FixtureLinks(host = null, sharingEnabled = true)

        assertNull(unregistered.linkTo("464821"))
        assertNull(unregistered.fixtureIdOf("https://links.mobtt.example/f/464821"))
    }

    @Test
    fun aPlayerLeagueOrTeamLinkPointsAtItsScreenOnTheLinksHost() {
        assertEquals("https://links.mobtt.example/p/20113", links.playerLinkTo("20113"))
        assertEquals("https://links.mobtt.example/l/5521", links.leagueLinkTo("5521"))
        assertEquals("https://links.mobtt.example/t/8846", links.teamLinkTo("8846"))
    }

    @Test
    fun aPlayerLeagueOrTeamLinkReadsBackAsItsId() {
        assertEquals("20113", links.playerIdOf("https://links.mobtt.example/p/20113"))
        assertEquals("5521", links.leagueIdOf("https://links.mobtt.example/l/5521"))
        assertEquals("8846", links.teamIdOf("https://links.mobtt.example/t/8846"))
    }

    @Test
    fun aMessengerSuffixDoesNotHideAPlayerLeagueOrTeam() {
        assertEquals("20113", links.playerIdOf("https://links.mobtt.example/p/20113/"))
        assertEquals("5521", links.leagueIdOf("https://links.mobtt.example/l/5521?utm_source=whatsapp"))
        assertEquals("8846", links.teamIdOf("HTTPS://Links.MobTT.example/t/8846#top"))
    }

    @Test
    fun aLinkOfAnotherKindIsNotALinkOfThisKind() {
        assertNull(links.playerIdOf("https://links.mobtt.example/t/8846"))
        assertNull(links.leagueIdOf("https://links.mobtt.example/p/20113"))
        assertNull(links.teamIdOf("https://links.mobtt.example/l/5521"))
        assertNull(links.teamIdOf("https://links.mobtt.example/f/464821"))
        assertNull(links.fixtureIdOf("https://links.mobtt.example/p/20113"))
    }

    @Test
    fun anythingElseIsNotAPlayerLeagueOrTeamLink() {
        listOf(
            "https://other.example/{k}/1",
            "https://links.mobtt.example.evil.example/{k}/1",
            "http://links.mobtt.example/{k}/1",
            "https://links.mobtt.example/{k}/",
            "https://links.mobtt.example/{k}",
            "https://links.mobtt.example/{k}/1/matches",
            "https://links.mobtt.example/{K}/1",
            "https://links.mobtt.example/{k}/1 2",
            "https://links.mobtt.example/c/1",
            "https://links.mobtt.example/x/1",
        ).forEach { template ->
            assertNull(links.playerIdOf(template.forKind("p")), template)
            assertNull(links.leagueIdOf(template.forKind("l")), template)
            assertNull(links.teamIdOf(template.forKind("t")), template)
        }
    }

    @Test
    fun withoutALinksDomainThereIsNoPlayerLeagueOrTeamLink() {
        val unregistered = FixtureLinks(host = null, sharingEnabled = true)

        assertNull(unregistered.playerLinkTo("20113"))
        assertNull(unregistered.leagueLinkTo("5521"))
        assertNull(unregistered.teamLinkTo("8846"))
        assertNull(unregistered.playerIdOf("https://links.mobtt.example/p/20113"))
        assertNull(unregistered.leagueIdOf("https://links.mobtt.example/l/5521"))
        assertNull(unregistered.teamIdOf("https://links.mobtt.example/t/8846"))
    }

    private fun String.forKind(kind: String) = replace("{k}", kind).replace("{K}", kind.uppercase())
}
