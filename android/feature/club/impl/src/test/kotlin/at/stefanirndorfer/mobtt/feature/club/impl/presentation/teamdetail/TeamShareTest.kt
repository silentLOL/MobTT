package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail

import at.stefanirndorfer.mobtt.core.ui.share.ShareContent
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.formatting.teamShare
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamShare
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class TeamShareTest {
    private val share = TeamShare(
        teamName = "TTC Olympic 1",
        clubName = "TTC Olympic",
        leagueName = "1. Landesliga Herren",
        standing = Standing(position = 2, teamId = "t1", teamName = "TTC Olympic 1", played = 6, points = 9),
        nextFixture = null,
    )

    @Test
    @Config(qualifiers = "en")
    fun theSharedTextNamesTheTeamItsClubAndLeagueInEnglish() {
        assertEquals(
            ShareContent(subject = "TTC Olympic 1 – Team", text = "Team: TTC Olympic 1 (TTC Olympic), 1. Landesliga Herren"),
            RuntimeEnvironment.getApplication().teamShare(share, link = null),
        )
    }

    @Test
    @Config(qualifiers = "de")
    fun theSharedTextNamesTheTeamItsClubAndLeagueInGerman() {
        assertEquals(
            ShareContent(subject = "TTC Olympic 1 – Mannschaft", text = "Mannschaft: TTC Olympic 1 (TTC Olympic), 1. Landesliga Herren"),
            RuntimeEnvironment.getApplication().teamShare(share, link = null),
        )
    }

    @Test
    @Config(qualifiers = "en")
    fun aTeamWithoutALeagueIsSharedWithoutOne() {
        assertEquals(
            ShareContent(subject = "TTC Olympic 1 – Team", text = "Team: TTC Olympic 1 (TTC Olympic)"),
            RuntimeEnvironment.getApplication().teamShare(share.copy(leagueName = null, standing = null), link = null),
        )
    }

    @Test
    @Config(qualifiers = "de")
    fun aTeamWithoutALeagueIsSharedWithoutOneInGerman() {
        assertEquals(
            ShareContent(subject = "TTC Olympic 1 – Mannschaft", text = "Mannschaft: TTC Olympic 1 (TTC Olympic)"),
            RuntimeEnvironment.getApplication().teamShare(share.copy(leagueName = null, standing = null), link = null),
        )
    }

    @Test
    @Config(qualifiers = "en")
    fun theTeamLinkEndsTheSharedText() {
        assertEquals(
            "Team: TTC Olympic 1 (TTC Olympic), 1. Landesliga Herren\n\nhttps://links.mobtt.example/t/t1",
            RuntimeEnvironment.getApplication().teamShare(share, link = "https://links.mobtt.example/t/t1").text,
        )
    }
}
