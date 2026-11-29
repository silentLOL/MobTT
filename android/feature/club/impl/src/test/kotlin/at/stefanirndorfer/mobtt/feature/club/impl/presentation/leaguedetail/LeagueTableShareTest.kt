package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail

import at.stefanirndorfer.mobtt.core.ui.share.ShareContent
import at.stefanirndorfer.mobtt.domain.club.Standing
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.formatting.leagueTableShare
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueTableShare
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class LeagueTableShareTest {
    private val share = LeagueTableShare(
        leagueName = "1. Landesliga Herren",
        standings = listOf(Standing(position = 1, teamId = "t1", teamName = "Olympic 1", played = 6, points = 10)),
        highlightTeamId = "t1",
        highlightIsMyTeam = false,
        drawnOn = LocalDate(2026, 11, 29),
    )

    @Test
    @Config(qualifiers = "en")
    fun theSharedTextNamesTheLeagueAndWhenTheTableWasDrawnInEnglish() {
        assertEquals(
            ShareContent(subject = "1. Landesliga Herren – League table", text = "League table: 1. Landesliga Herren, as of Nov 29, 2026"),
            RuntimeEnvironment.getApplication().leagueTableShare(share, link = null),
        )
    }

    @Test
    @Config(qualifiers = "de")
    fun theSharedTextNamesTheLeagueAndWhenTheTableWasDrawnInGerman() {
        assertEquals(
            ShareContent(subject = "1. Landesliga Herren – Ligatabelle", text = "Ligatabelle: 1. Landesliga Herren, Stand 29.11.2026"),
            RuntimeEnvironment.getApplication().leagueTableShare(share, link = null),
        )
    }

    @Test
    @Config(qualifiers = "en")
    fun theLeagueLinkEndsTheSharedText() {
        assertEquals(
            "League table: 1. Landesliga Herren, as of Nov 29, 2026\n\nhttps://links.mobtt.example/l/l1",
            RuntimeEnvironment.getApplication().leagueTableShare(share, link = "https://links.mobtt.example/l/l1").text,
        )
    }
}
