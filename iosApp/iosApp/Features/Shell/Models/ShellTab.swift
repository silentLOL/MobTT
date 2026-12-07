import SwiftUI

enum ShellTab: Hashable, CaseIterable {
    case home
    case league
    case club
    case players

    var icon: BatIcon {
        switch self {
        case .home: .home
        case .league: .league
        case .club: .club
        case .players: .search
        }
    }

    /// The `screen` value the main tab is reported with.
    var analyticsScreen: String {
        switch self {
        case .home: AnalyticsScreen.home
        case .league: AnalyticsScreen.league
        case .club: AnalyticsScreen.club
        case .players: AnalyticsScreen.players
        }
    }

    var label: LocalizedStringResource {
        switch self {
        case .home: "core_tab_home_label"
        case .league: "core_tab_league_label"
        case .club: "core_tab_club_label"
        case .players: "core_tab_players_label"
        }
    }
}
