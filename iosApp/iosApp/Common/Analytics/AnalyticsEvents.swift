/// Event names, parameter keys and values of `docs/ANALYTICS.md`. Keep this file and that catalog in step.
enum AnalyticsEvent {
    static let screenView = "screen_view"
    static let mainTabSelected = "main_tab_selected"
    static let myPlayerSelected = "my_player_selected"
    static let myClubSelected = "my_club_selected"
    static let favoriteToggled = "favorite_toggled"
    static let detailOpened = "detail_opened"
    static let searchPerformed = "search_performed"
    static let consentChanged = "consent_changed"
    static let settingChanged = "setting_changed"
    static let ratingInfoOpened = "rating_info_opened"
    static let ratingHistoryShareTapped = "rating_history_share_tapped"
    static let leagueTableShareTapped = "league_table_share_tapped"
    static let teamShareTapped = "team_share_tapped"
    static let reviewPromptRequested = "review_prompt_requested"
    static let fixtureShareTapped = "fixture_share_tapped"
    static let fixtureLinkOpened = "fixture_link_opened"
    static let playerLinkOpened = "player_link_opened"
    static let leagueLinkOpened = "league_link_opened"
    static let teamLinkOpened = "team_link_opened"
    static let fixtureVenueTapped = "fixture_venue_tapped"
    static let supportLinkOpened = "support_link_opened"
    static let privacyPolicyOpened = "privacy_policy_opened"
    static let leagueDetailTabSelected = "league_detail_tab_selected"
    static let noConnectionShown = "no_connection_shown"
    static let pullToRefresh = "pull_to_refresh"
}

enum AnalyticsParam {
    static let screen = "screen"
    static let firebaseScreen = "firebase_screen"
    static let firebaseScreenClass = "firebase_screen_class"
    static let source = "source"
    static let kind = "kind"
    static let id = "id"
    static let enabled = "enabled"
    static let from = "from"
    static let queryLength = "query_length"
    static let setting = "setting"
    static let value = "value"
    static let status = "status"
    static let start = "start"
    static let tab = "tab"
    static let result = "result"
}

enum AnalyticsScreen {
    static let home = "home"
    static let league = "league"
    static let players = "players"
    static let choosePlayer = "choose_player"
    static let chooseClub = "choose_club"
    static let club = "club"
    static let playerDetail = "player_detail"
    static let teamDetail = "team_detail"
    static let leagueDetail = "league_detail"
    static let fixtureDetail = "fixture_detail"
    static let settings = "settings"
    static let licenses = "licenses"
    /// Not a screen: the app-wide snackbar for a refresh that failed behind cached data.
    static let staleData = "stale_data"
}

enum AnalyticsSetting {
    static let appearance = "appearance"
}

enum AnalyticsKind {
    static let player = "player"
    static let club = "club"
    static let team = "team"
    static let league = "league"
    static let fixture = "fixture"
}

enum AnalyticsFixtureStatus {
    static let scheduled = "scheduled"
    static let finished = "finished"
}

enum AnalyticsResult {
    static let success = "success"
    static let failure = "failure"
}

enum AnalyticsStart {
    static let cold = "cold"
    static let running = "running"
}

enum AnalyticsTab {
    static let standings = "standings"
    static let fixtures = "fixtures"
    static let ranking = "ranking"
}

enum AnalyticsSource {
    static let home = "home"
    static let settings = "settings"
    static let prompt = "prompt"
}

extension AnalyticsTracker {
    func leagueDetailTabSelected(tab: String) {
        logEvent(AnalyticsEvent.leagueDetailTabSelected, parameters: [AnalyticsParam.tab: tab])
    }

    func screenView(_ screen: String) {
        logEvent(
            AnalyticsEvent.screenView,
            parameters: [AnalyticsParam.firebaseScreen: screen, AnalyticsParam.firebaseScreenClass: screen]
        )
    }

    func mainTabSelected(_ screen: String) {
        logEvent(AnalyticsEvent.mainTabSelected, parameters: [AnalyticsParam.screen: screen])
    }

    func myPlayerSelected(source: String) {
        logEvent(AnalyticsEvent.myPlayerSelected, parameters: [AnalyticsParam.source: source])
    }

    func myClubSelected(source: String) {
        logEvent(AnalyticsEvent.myClubSelected, parameters: [AnalyticsParam.source: source])
    }

    func favoriteToggled(kind: String, id: String, enabled: Bool) {
        logEvent(AnalyticsEvent.favoriteToggled, parameters: [
            AnalyticsParam.kind: kind,
            AnalyticsParam.id: id,
            AnalyticsParam.enabled: String(enabled),
        ])
    }

    func detailOpened(kind: String, id: String, from: String) {
        logEvent(AnalyticsEvent.detailOpened, parameters: [
            AnalyticsParam.kind: kind,
            AnalyticsParam.id: id,
            AnalyticsParam.from: from,
        ])
    }

    /// Sends the length of `query`, never the text.
    func searchPerformed(screen: String, query: String) {
        logEvent(AnalyticsEvent.searchPerformed, parameters: [
            AnalyticsParam.screen: screen,
            AnalyticsParam.queryLength: query.trimmingCharacters(in: .whitespacesAndNewlines).count,
        ])
    }

    func noConnectionShown(screen: String) {
        logEvent(AnalyticsEvent.noConnectionShown, parameters: [AnalyticsParam.screen: screen])
    }

    func pullToRefresh(screen: String, success: Bool) {
        logEvent(AnalyticsEvent.pullToRefresh, parameters: [
            AnalyticsParam.screen: screen,
            AnalyticsParam.result: success ? AnalyticsResult.success : AnalyticsResult.failure,
        ])
    }

    func ratingInfoOpened() {
        logEvent(AnalyticsEvent.ratingInfoOpened, parameters: [:])
    }

    func ratingHistoryShareTapped() {
        logEvent(AnalyticsEvent.ratingHistoryShareTapped, parameters: [:])
    }

    func leagueTableShareTapped() {
        logEvent(AnalyticsEvent.leagueTableShareTapped, parameters: [:])
    }

    func teamShareTapped() {
        logEvent(AnalyticsEvent.teamShareTapped, parameters: [:])
    }

    func reviewPromptRequested() {
        logEvent(AnalyticsEvent.reviewPromptRequested, parameters: [:])
    }

    func fixtureLinkOpened(start: String) {
        logEvent(AnalyticsEvent.fixtureLinkOpened, parameters: [AnalyticsParam.start: start])
    }

    func playerLinkOpened(start: String) {
        logEvent(AnalyticsEvent.playerLinkOpened, parameters: [AnalyticsParam.start: start])
    }

    func leagueLinkOpened(start: String) {
        logEvent(AnalyticsEvent.leagueLinkOpened, parameters: [AnalyticsParam.start: start])
    }

    func teamLinkOpened(start: String) {
        logEvent(AnalyticsEvent.teamLinkOpened, parameters: [AnalyticsParam.start: start])
    }

    func fixtureShareTapped(status: String) {
        logEvent(AnalyticsEvent.fixtureShareTapped, parameters: [AnalyticsParam.status: status])
    }

    func fixtureVenueTapped(status: String) {
        logEvent(AnalyticsEvent.fixtureVenueTapped, parameters: [AnalyticsParam.status: status])
    }

    func supportLinkOpened() {
        logEvent(AnalyticsEvent.supportLinkOpened, parameters: [:])
    }

    func privacyPolicyOpened() {
        logEvent(AnalyticsEvent.privacyPolicyOpened, parameters: [:])
    }

    func settingChanged(setting: String, value: String) {
        logEvent(AnalyticsEvent.settingChanged, parameters: [
            AnalyticsParam.setting: setting,
            AnalyticsParam.value: value,
        ])
    }

    func consentChanged(enabled: Bool, source: String) {
        logEvent(AnalyticsEvent.consentChanged, parameters: [
            AnalyticsParam.enabled: String(enabled),
            AnalyticsParam.source: source,
        ])
    }
}
