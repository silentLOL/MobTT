import Testing

@testable import MobTT

@MainActor
struct FixtureLinkViewModelTests {
    @Test func aFixtureLinkOpensItsFixtureAndReportsAColdStart() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics)
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.linkReceived(url: "https://links.mobtt.example/f/464821", coldStart: true))

        guard case .openFixture(let fixtureId) = await iterator.next() else {
            Issue.record("Expected an openFixture event")
            return
        }
        #expect(fixtureId == "464821")
        #expect(analytics.events == [LoggedEvent("fixture_link_opened", ["start": "cold"])])
    }

    @Test func aFixtureLinkWhileRunningIsReportedAsRunning() {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics)

        viewModel.onAction(.linkReceived(url: "https://links.mobtt.example/f/464821", coldStart: false))

        #expect(analytics.events == [LoggedEvent("fixture_link_opened", ["start": "running"])])
    }

    @Test func playerLeagueAndTeamLinksOpenTheirScreensAndReportTheirOwnEvents() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics)
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.linkReceived(url: "https://links.mobtt.example/p/12", coldStart: true))
        viewModel.onAction(.linkReceived(url: "https://links.mobtt.example/l/34", coldStart: false))
        viewModel.onAction(.linkReceived(url: "https://links.mobtt.example/t/8846", coldStart: false))

        guard case .openPlayer(let playerId) = await iterator.next(),
              case .openLeague(let leagueId) = await iterator.next(),
              case .openTeam(let teamId) = await iterator.next() else {
            Issue.record("Expected openPlayer, openLeague and openTeam events")
            return
        }
        #expect([playerId, leagueId, teamId] == ["12", "34", "8846"])
        #expect(analytics.events == [
            LoggedEvent("player_link_opened", ["start": "cold"]),
            LoggedEvent("league_link_opened", ["start": "running"]),
            LoggedEvent("team_link_opened", ["start": "running"]),
        ])
    }

    @Test func anythingElseChangesNothing() {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(analytics: analytics)

        viewModel.onAction(.linkReceived(url: "https://links.mobtt.example/c/12", coldStart: true))
        viewModel.onAction(.linkReceived(url: "https://other.example/t/8846", coldStart: true))

        #expect(analytics.events.isEmpty)
    }

    /// Reads links like the shared `FixtureLinks`, which has its own tests.
    private func makeViewModel(analytics: RecordingAnalyticsTracker) -> FixtureLinkViewModel {
        func idOf(_ kind: String) -> (String) -> String? {
            { url in
                let prefix = "https://links.mobtt.example/\(kind)/"
                return url.hasPrefix(prefix) ? String(url.dropFirst(prefix.count)) : nil
            }
        }
        return FixtureLinkViewModel(
            fixtureIdOf: idOf("f"),
            playerIdOf: idOf("p"),
            leagueIdOf: idOf("l"),
            teamIdOf: idOf("t"),
            analytics: analytics
        )
    }
}
