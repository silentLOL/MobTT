import Foundation
import Observation
import Shared

/// Turns a link the app was opened with into the Fixture, Player, League or Team it names; anything else is ignored.
@MainActor
@Observable
final class FixtureLinkViewModel {
    @ObservationIgnored private let eventStream = EventChannel<FixtureLinkEvent>()
    @ObservationIgnored private let fixtureIdOf: (String) -> String?
    @ObservationIgnored private let playerIdOf: (String) -> String?
    @ObservationIgnored private let leagueIdOf: (String) -> String?
    @ObservationIgnored private let teamIdOf: (String) -> String?
    @ObservationIgnored private let analytics: any AnalyticsTracker

    var events: AsyncStream<FixtureLinkEvent> { eventStream.stream }

    init(
        fixtureIdOf: @escaping (String) -> String? = { KoinHelper.shared.fixtureIdOfLink(url: $0) },
        playerIdOf: @escaping (String) -> String? = { KoinHelper.shared.playerIdOfLink(url: $0) },
        leagueIdOf: @escaping (String) -> String? = { KoinHelper.shared.leagueIdOfLink(url: $0) },
        teamIdOf: @escaping (String) -> String? = { KoinHelper.shared.teamIdOfLink(url: $0) },
        analytics: any AnalyticsTracker = AppAnalytics.tracker
    ) {
        self.fixtureIdOf = fixtureIdOf
        self.playerIdOf = playerIdOf
        self.leagueIdOf = leagueIdOf
        self.teamIdOf = teamIdOf
        self.analytics = analytics
    }

    func onAction(_ action: FixtureLinkAction) {
        switch action {
        case .linkReceived(let url, let coldStart):
            let start = coldStart ? AnalyticsStart.cold : AnalyticsStart.running
            if let fixtureId = fixtureIdOf(url) {
                analytics.fixtureLinkOpened(start: start)
                eventStream.yield(.openFixture(fixtureId: fixtureId))
            } else if let playerId = playerIdOf(url) {
                analytics.playerLinkOpened(start: start)
                eventStream.yield(.openPlayer(playerId: playerId))
            } else if let leagueId = leagueIdOf(url) {
                analytics.leagueLinkOpened(start: start)
                eventStream.yield(.openLeague(leagueId: leagueId))
            } else if let teamId = teamIdOf(url) {
                analytics.teamLinkOpened(start: start)
                eventStream.yield(.openTeam(teamId: teamId))
            }
        }
    }
}
