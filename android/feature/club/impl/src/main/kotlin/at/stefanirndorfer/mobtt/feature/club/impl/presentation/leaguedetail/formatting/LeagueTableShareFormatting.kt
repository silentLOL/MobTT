package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.formatting

import android.content.Context
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.share.ShareContent
import at.stefanirndorfer.mobtt.core.ui.share.endingWith
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models.LeagueTableShare
import kotlinx.datetime.LocalDate
import java.text.DateFormat
import java.util.Date
import java.util.Locale
import java.util.TimeZone

/** The short text next to the League table picture: the League and the day the table was drawn, then the League [link]. */
fun Context.leagueTableShare(share: LeagueTableShare, link: String?): ShareContent = ShareContent(
    subject = getString(R.string.league_detail_table_share_subject, share.leagueName),
    text = getString(R.string.league_detail_table_share_text, share.leagueName, dayLabel(share.drawnOn, resources.configuration.locales[0])).endingWith(link),
)

/** A day in the medium date style of [locale], e.g. "Nov 29, 2026". */
internal fun dayLabel(date: LocalDate, locale: Locale): String {
    val format = DateFormat.getDateInstance(DateFormat.MEDIUM, locale)
    format.timeZone = TimeZone.getTimeZone("UTC")
    return format.format(Date(date.toEpochDays() * MILLIS_PER_DAY))
}

private const val MILLIS_PER_DAY = 86_400_000L
