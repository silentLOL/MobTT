package at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail

import at.stefanirndorfer.mobtt.core.ui.share.ShareContent
import at.stefanirndorfer.mobtt.domain.rating.Rating
import at.stefanirndorfer.mobtt.domain.rating.RatingUpdate
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.formatting.ratingHistoryShare
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistoryShare
import kotlinx.datetime.LocalDate
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config
import kotlin.test.assertEquals

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [33])
class RatingHistoryShareTest {
    private val share = RatingHistoryShare(
        playerName = "Anna Gruber",
        current = Rating(519, 86),
        updates = listOf(RatingUpdate(LocalDate(2026, 10, 25), "OÖTTV KW 43", Rating(447, 66), Rating(519, 86), 72)),
    )

    @Test
    @Config(qualifiers = "en")
    fun theSharedTextNamesThePlayerAndTheirRatingInEnglish() {
        assertEquals(
            ShareContent(subject = "Anna Gruber – Rating history", text = "Anna Gruber: Rating 519 ±86"),
            RuntimeEnvironment.getApplication().ratingHistoryShare(share, link = null),
        )
    }

    @Test
    @Config(qualifiers = "de")
    fun theSharedTextNamesThePlayerAndTheirRatingInGerman() {
        assertEquals(
            ShareContent(subject = "Anna Gruber – Ratingverlauf", text = "Anna Gruber: Rating 519 ±86"),
            RuntimeEnvironment.getApplication().ratingHistoryShare(share, link = null),
        )
    }

    @Test
    @Config(qualifiers = "en")
    fun thePlayerLinkEndsTheSharedText() {
        assertEquals(
            "Anna Gruber: Rating 519 ±86\n\nhttps://links.mobtt.example/p/p1",
            RuntimeEnvironment.getApplication().ratingHistoryShare(share, link = "https://links.mobtt.example/p/p1").text,
        )
    }
}
