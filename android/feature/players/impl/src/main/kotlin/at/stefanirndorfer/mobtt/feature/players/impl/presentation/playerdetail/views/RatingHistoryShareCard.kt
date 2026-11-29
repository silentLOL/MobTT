package at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.views

import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.share.ShareImageFrame
import at.stefanirndorfer.mobtt.designsystem.preview.BatPreviewSurface
import at.stefanirndorfer.mobtt.designsystem.preview.BatScreenPreview
import at.stefanirndorfer.mobtt.designsystem.theme.BatDesign
import at.stefanirndorfer.mobtt.designsystem.ui.components.BAT_CHART_MAX_DOTS
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroCard
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatHeroPillRow
import at.stefanirndorfer.mobtt.designsystem.ui.components.BatRatingChart
import at.stefanirndorfer.mobtt.domain.rating.Rating
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistoryShare
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.preview.ratingHistoryPreview
import kotlinx.datetime.LocalDate

/**
 * The part of the share image that is the Rating history's own: a red card with the Player, their current Rating and the
 * dates the chart covers, and the chart itself as it is on screen. Drawn inside a `ShareImageFrame`.
 */
@Composable
fun ColumnScope.RatingHistoryShareCard(share: RatingHistoryShare) {
    val updates = share.updates
    BatHeroCard(modifier = Modifier.fillMaxWidth()) {
        BatHeroPillRow(text = stringResource(R.string.player_detail_rating_history_title))
        Text(text = share.playerName, color = BatDesign.colors.onHero, style = BatDesign.typography.title)
        Text(
            text = "${share.current.points} ±${share.current.deviation}",
            modifier = Modifier.padding(top = BatDesign.spacing.sm),
            color = BatDesign.colors.onHero,
            style = BatDesign.typography.display.copy(fontFeatureSettings = "tnum"),
        )
        Text(
            text = listOf(updates.first().date, updates.last().date).distinct().joinToString(" \u2013 ") { dayLabel(it) },
            color = BatDesign.colors.onHero,
            style = BatDesign.typography.body,
        )
    }
    BatRatingChart(
        points = updates.map { it.toChartPoint() },
        xLabel = ::monthLabel,
        contentDescription = stringResource(R.string.player_detail_rating_history_title),
        showDots = updates.size <= BAT_CHART_MAX_DOTS,
    )
}

private val previewShare = RatingHistoryShare(
    playerName = "Anna Gruber",
    current = Rating(590, 70),
    updates = ratingHistoryPreview.updates,
)

@BatScreenPreview
@Composable
private fun RatingHistoryShareCardPreview() {
    BatPreviewSurface { ShareImageFrame(qrCode = null) { RatingHistoryShareCard(previewShare) } }
}

@BatScreenPreview
@Composable
private fun RatingHistoryShareCardSingleUpdatePreview() {
    BatPreviewSurface { ShareImageFrame(qrCode = null) { RatingHistoryShareCard(previewShare.copy(updates = previewShare.updates.take(1))) } }
}

@BatScreenPreview
@Composable
private fun RatingHistoryShareCardLongHistoryPreview() {
    val first = previewShare.updates.first()
    val long = List(LONG_HISTORY_UPDATES) { week ->
        first.copy(date = LocalDate.fromEpochDays(first.date.toEpochDays() + week * DAYS_PER_WEEK), after = Rating(500 + week * POINTS_PER_WEEK, 70))
    }
    BatPreviewSurface { ShareImageFrame(qrCode = null) { RatingHistoryShareCard(previewShare.copy(updates = long)) } }
}

private const val LONG_HISTORY_UPDATES = 80
private const val DAYS_PER_WEEK = 7L
private const val POINTS_PER_WEEK = 3
