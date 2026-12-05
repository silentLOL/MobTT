package at.stefanirndorfer.mobtt.core.analytics

/** Event names, parameter keys and values of `docs/ANALYTICS.md`. Keep this file and that catalog in step. */
object AnalyticsEvent {
    const val SCREEN_VIEW = "screen_view"
    const val MAIN_TAB_SELECTED = "main_tab_selected"
    const val MY_PLAYER_SELECTED = "my_player_selected"
    const val MY_CLUB_SELECTED = "my_club_selected"
    const val FAVORITE_TOGGLED = "favorite_toggled"
    const val DETAIL_OPENED = "detail_opened"
    const val SEARCH_PERFORMED = "search_performed"
    const val CONSENT_CHANGED = "consent_changed"
    const val SETTING_CHANGED = "setting_changed"
    const val RATING_INFO_OPENED = "rating_info_opened"
    const val RATING_HISTORY_SHARE_TAPPED = "rating_history_share_tapped"
    const val LEAGUE_TABLE_SHARE_TAPPED = "league_table_share_tapped"
    const val TEAM_SHARE_TAPPED = "team_share_tapped"
    const val FIXTURE_SHARE_TAPPED = "fixture_share_tapped"
    const val FIXTURE_LINK_OPENED = "fixture_link_opened"
    const val PLAYER_LINK_OPENED = "player_link_opened"
    const val LEAGUE_LINK_OPENED = "league_link_opened"
    const val TEAM_LINK_OPENED = "team_link_opened"
    const val FIXTURE_VENUE_TAPPED = "fixture_venue_tapped"
    const val SUPPORT_LINK_OPENED = "support_link_opened"
    const val PRIVACY_POLICY_OPENED = "privacy_policy_opened"
    const val LEAGUE_DETAIL_TAB_SELECTED = "league_detail_tab_selected"
    const val REVIEW_PROMPT_REQUESTED = "review_prompt_requested"
    const val NO_CONNECTION_SHOWN = "no_connection_shown"
    const val PULL_TO_REFRESH = "pull_to_refresh"
}

object AnalyticsParam {
    const val SCREEN = "screen"
    const val FIREBASE_SCREEN = "firebase_screen"
    const val FIREBASE_SCREEN_CLASS = "firebase_screen_class"
    const val SOURCE = "source"
    const val KIND = "kind"
    const val ENABLED = "enabled"
    const val FROM = "from"
    const val QUERY_LENGTH = "query_length"
    const val SETTING = "setting"
    const val VALUE = "value"
    const val STATUS = "status"
    const val START = "start"
    const val TAB = "tab"
    const val RESULT = "result"
}

object AnalyticsScreen {
    const val HOME = "home"
    const val PLAYERS = "players"
    const val CHOOSE_PLAYER = "choose_player"
    const val CHOOSE_CLUB = "choose_club"
    const val CLUB = "club"
    const val PLAYER_DETAIL = "player_detail"
    const val TEAM_DETAIL = "team_detail"
    const val LEAGUE = "league"
    const val LEAGUE_DETAIL = "league_detail"
    const val FIXTURE_DETAIL = "fixture_detail"
    const val SETTINGS = "settings"
    const val LICENSES = "licenses"

    /** Not a screen: the app-wide snackbar for a refresh that failed behind cached data. */
    const val STALE_DATA = "stale_data"
}

object AnalyticsSetting {
    const val APPEARANCE = "appearance"
}

object AnalyticsKind {
    const val PLAYER = "player"
    const val CLUB = "club"
    const val TEAM = "team"
    const val LEAGUE = "league"
    const val FIXTURE = "fixture"
}

object AnalyticsFixtureStatus {
    const val SCHEDULED = "scheduled"
    const val FINISHED = "finished"
}

object AnalyticsTab {
    const val STANDINGS = "standings"
    const val FIXTURES = "fixtures"
    const val RANKING = "ranking"
}

object AnalyticsResult {
    const val SUCCESS = "success"
    const val FAILURE = "failure"
}

object AnalyticsStart {
    const val COLD = "cold"
    const val RUNNING = "running"
}

object AnalyticsSource {
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val PROMPT = "prompt"
}

fun AnalyticsTracker.screenView(screen: String) = logEvent(
    AnalyticsEvent.SCREEN_VIEW,
    mapOf(AnalyticsParam.FIREBASE_SCREEN to screen, AnalyticsParam.FIREBASE_SCREEN_CLASS to screen),
)

fun AnalyticsTracker.mainTabSelected(screen: String) = logEvent(AnalyticsEvent.MAIN_TAB_SELECTED, mapOf(AnalyticsParam.SCREEN to screen))

fun AnalyticsTracker.myPlayerSelected(source: String) = logEvent(AnalyticsEvent.MY_PLAYER_SELECTED, mapOf(AnalyticsParam.SOURCE to source))

fun AnalyticsTracker.myClubSelected(source: String) = logEvent(AnalyticsEvent.MY_CLUB_SELECTED, mapOf(AnalyticsParam.SOURCE to source))

fun AnalyticsTracker.favoriteToggled(kind: String, enabled: Boolean) = logEvent(
    AnalyticsEvent.FAVORITE_TOGGLED,
    mapOf(AnalyticsParam.KIND to kind, AnalyticsParam.ENABLED to enabled.toString()),
)

fun AnalyticsTracker.detailOpened(kind: String, from: String) = logEvent(
    AnalyticsEvent.DETAIL_OPENED,
    mapOf(AnalyticsParam.KIND to kind, AnalyticsParam.FROM to from),
)

fun AnalyticsTracker.leagueDetailTabSelected(tab: String) = logEvent(AnalyticsEvent.LEAGUE_DETAIL_TAB_SELECTED, mapOf(AnalyticsParam.TAB to tab))

fun AnalyticsTracker.noConnectionShown(screen: String) = logEvent(AnalyticsEvent.NO_CONNECTION_SHOWN, mapOf(AnalyticsParam.SCREEN to screen))

fun AnalyticsTracker.pullToRefresh(screen: String, success: Boolean) = logEvent(
    AnalyticsEvent.PULL_TO_REFRESH,
    mapOf(AnalyticsParam.SCREEN to screen, AnalyticsParam.RESULT to if (success) AnalyticsResult.SUCCESS else AnalyticsResult.FAILURE),
)

fun AnalyticsTracker.ratingInfoOpened() = logEvent(AnalyticsEvent.RATING_INFO_OPENED, emptyMap())

fun AnalyticsTracker.ratingHistoryShareTapped() = logEvent(AnalyticsEvent.RATING_HISTORY_SHARE_TAPPED, emptyMap())

fun AnalyticsTracker.leagueTableShareTapped() = logEvent(AnalyticsEvent.LEAGUE_TABLE_SHARE_TAPPED, emptyMap())

fun AnalyticsTracker.teamShareTapped() = logEvent(AnalyticsEvent.TEAM_SHARE_TAPPED, emptyMap())

fun AnalyticsTracker.reviewPromptRequested() = logEvent(AnalyticsEvent.REVIEW_PROMPT_REQUESTED, emptyMap())

fun AnalyticsTracker.fixtureLinkOpened(start: String) = logEvent(AnalyticsEvent.FIXTURE_LINK_OPENED, mapOf(AnalyticsParam.START to start))

fun AnalyticsTracker.playerLinkOpened(start: String) = logEvent(AnalyticsEvent.PLAYER_LINK_OPENED, mapOf(AnalyticsParam.START to start))

fun AnalyticsTracker.leagueLinkOpened(start: String) = logEvent(AnalyticsEvent.LEAGUE_LINK_OPENED, mapOf(AnalyticsParam.START to start))

fun AnalyticsTracker.teamLinkOpened(start: String) = logEvent(AnalyticsEvent.TEAM_LINK_OPENED, mapOf(AnalyticsParam.START to start))

fun AnalyticsTracker.fixtureShareTapped(status: String) = logEvent(AnalyticsEvent.FIXTURE_SHARE_TAPPED, mapOf(AnalyticsParam.STATUS to status))

fun AnalyticsTracker.fixtureVenueTapped(status: String) = logEvent(AnalyticsEvent.FIXTURE_VENUE_TAPPED, mapOf(AnalyticsParam.STATUS to status))

fun AnalyticsTracker.supportLinkOpened() = logEvent(AnalyticsEvent.SUPPORT_LINK_OPENED, emptyMap())

fun AnalyticsTracker.privacyPolicyOpened() = logEvent(AnalyticsEvent.PRIVACY_POLICY_OPENED, emptyMap())

/** Sends the length of [query], never the text. */
fun AnalyticsTracker.searchPerformed(screen: String, query: String) = logEvent(
    AnalyticsEvent.SEARCH_PERFORMED,
    mapOf(AnalyticsParam.SCREEN to screen, AnalyticsParam.QUERY_LENGTH to query.trim().length.toLong()),
)

fun AnalyticsTracker.consentChanged(enabled: Boolean, source: String) = logEvent(
    AnalyticsEvent.CONSENT_CHANGED,
    mapOf(AnalyticsParam.ENABLED to enabled.toString(), AnalyticsParam.SOURCE to source),
)

fun AnalyticsTracker.settingChanged(setting: String, value: String) = logEvent(
    AnalyticsEvent.SETTING_CHANGED,
    mapOf(AnalyticsParam.SETTING to setting, AnalyticsParam.VALUE to value),
)
