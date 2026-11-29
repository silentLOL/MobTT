package at.stefanirndorfer.mobtt.domain.reviewprompt

import kotlinx.datetime.LocalDate
import kotlinx.datetime.TimeZone
import kotlinx.datetime.toLocalDateTime
import kotlin.time.Duration
import kotlin.time.Duration.Companion.days
import kotlin.time.Instant

internal const val REQUIRED_VIEWS = 5
internal const val REQUIRED_VIEW_DAYS = 2
internal const val REQUIRED_LAUNCHES = 3
internal const val REQUIRED_DAYS_SINCE_FIRST_LAUNCH = 3
internal val REQUEST_COOLDOWN: Duration = 90.days

internal fun Instant.localDate(timeZone: TimeZone): LocalDate = toLocalDateTime(timeZone).date

internal fun ReviewPromptState.withLaunch(now: Instant): ReviewPromptState = copy(firstLaunch = firstLaunch ?: now, launchCount = launchCount + 1)

internal fun ReviewPromptState.withView(today: LocalDate): ReviewPromptState = copy(
    viewCount = viewCount + 1,
    viewDayCount = if (lastViewDay == today) {
        viewDayCount
    } else {
        viewDayCount + 1
    },
    lastViewDay = today,
)

/** A request is recorded the moment it is made: the OS never says whether the prompt was shown or answered. */
internal fun ReviewPromptState.withRequest(now: Instant, appVersion: String): ReviewPromptState = copy(
    viewCount = 0,
    viewDayCount = 0,
    lastViewDay = null,
    lastRequest = now,
    lastRequestVersion = appVersion,
)

internal fun ReviewPromptState.isDue(
    settings: ReviewPromptSettings,
    now: Instant,
    timeZone: TimeZone,
): Boolean {
    if (!settings.enabled) {
        return false
    }
    if (viewCount < REQUIRED_VIEWS || viewDayCount < REQUIRED_VIEW_DAYS) {
        return false
    }
    if (launchCount < REQUIRED_LAUNCHES) {
        return false
    }
    val first = firstLaunch ?: return false
    val daysSinceFirstLaunch = now.localDate(timeZone).toEpochDays() - first.localDate(timeZone).toEpochDays()
    if (daysSinceFirstLaunch < REQUIRED_DAYS_SINCE_FIRST_LAUNCH) {
        return false
    }
    if (lastRequest != null && now - lastRequest < REQUEST_COOLDOWN) {
        return false
    }
    if (lastRequestVersion == settings.appVersion) {
        return false
    }
    return true
}
