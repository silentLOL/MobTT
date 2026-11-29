import Foundation
import Shared
import Testing

@testable import MobTT

/// The Review prompt's view of one visit to Player detail: what it is told, and what it does when the screen is popped.
@MainActor
struct PlayerDetailReviewPromptTests {
    @Test func aRatingHistoryThatLoadedIsCountedOnceHoweverOftenItReloads() async {
        let visit = RecordingReviewVisit()
        let viewModel = makeViewModel(visit: visit)

        await open(viewModel)
        viewModel.onAction(.ratingHistorySpanChosen(.all))
        viewModel.onAction(.ratingHistoryRetryClicked)
        await settle()

        #expect(visit.events == ["loaded"])
    }

    @Test func aRatingHistoryThatCannotBeLoadedIsReportedAsUnavailable() async {
        let visit = RecordingReviewVisit()
        let viewModel = makeViewModel(visit: visit, loadRatingHistory: { _ in unavailable })

        await open(viewModel)

        #expect(visit.events == ["unavailable"])
    }

    @Test func aPlayerWithoutARatingHistoryCountsNoView() async {
        let visit = RecordingReviewVisit()
        let viewModel = makeViewModel(visit: visit, loadRatingsCentralId: { _, _ in DataResultSuccess<NSString>(value: nil) })

        viewModel.loadIfNeeded()
        await settle()

        #expect(visit.events.isEmpty)
    }

    @Test func aRatingHistoryWithoutAnyRatingUpdateCountsNoView() async {
        let visit = RecordingReviewVisit()
        let viewModel = makeViewModel(visit: visit, loadRatingHistory: { _ in DataResultSuccess(value: RatingHistory(updates: [])) })

        await open(viewModel)
        await settle()

        #expect(visit.events.isEmpty)
    }

    @Test func aScreenThatIsStillOpenHasNotLeft() async {
        let visit = RecordingReviewVisit(asks: true)
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(visit: visit, analytics: analytics)

        await open(viewModel)
        await settle()

        #expect(visit.events == ["loaded"])
        #expect(analytics.events.isEmpty)
        withExtendedLifetime(viewModel) {}
    }

    @Test func poppingTheScreenLeavesTheVisitAndLogsTheRequestWhenTheShellAsked() async {
        let visit = RecordingReviewVisit(asks: true)
        let analytics = RecordingAnalyticsTracker()
        var viewModel: PlayerDetailViewModel? = makeViewModel(visit: visit, analytics: analytics)
        await open(viewModel!)

        viewModel = nil
        await eventually { visit.events.contains("leave") }
        await eventually { !analytics.events.isEmpty }

        #expect(analytics.events == [LoggedEvent("review_prompt_requested")])
    }

    @Test func poppingTheScreenLogsNothingWhenNoReviewIsDue() async {
        let visit = RecordingReviewVisit(asks: false)
        let analytics = RecordingAnalyticsTracker()
        var viewModel: PlayerDetailViewModel? = makeViewModel(visit: visit, analytics: analytics)
        await open(viewModel!)

        viewModel = nil
        await eventually { visit.events.contains("leave") }
        await settle()

        #expect(analytics.events.isEmpty)
    }

    @Test func leavingWaitsForTheViewToBeCounted() async {
        let visit = RecordingReviewVisit(asks: true, countingTakes: .milliseconds(100))
        var viewModel: PlayerDetailViewModel? = makeViewModel(visit: visit)
        await open(viewModel!)

        viewModel = nil
        await eventually { visit.events.contains("leave") }

        #expect(visit.events == ["loaded", "loaded done", "leave"])
    }

    private func open(_ viewModel: PlayerDetailViewModel) async {
        viewModel.loadIfNeeded()
        await eventually {
            guard case .content(let detail) = viewModel.uiState else { return false }
            return detail.ratingHistory != nil && detail.ratingHistory?.history != .loading
        }
    }

    private func makeViewModel(
        visit: RecordingReviewVisit,
        loadRatingsCentralId: @escaping (String, [String]) async throws -> DataResult = { _, _ in DataResultSuccess(value: "163468" as NSString) },
        loadRatingHistory: @escaping (String) async throws -> DataResult = { _ in history },
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker()
    ) -> PlayerDetailViewModel {
        PlayerDetailViewModel(
            playerId: "p1",
            loadPlayer: { _ in DataResultSuccess(value: Player(id: "p1", name: "Anna Gruber", clubId: "1")) },
            loadClub: { _ in DataResultSuccess(value: PlayerClub(clubName: "TTC Olympic", associationCode: "WTTV")) },
            loadTeams: { _ in
                DataResultSuccess(value: PlayerTeams(teams: [Team(id: "t1", name: "TTC Olympic 1", clubId: "1", leagueId: "l1")], rcPoints: 1992, ageGroup: "U171"))
            },
            ratingHistoryEnabled: true,
            loadRatingsCentralId: loadRatingsCentralId,
            loadRatingHistory: loadRatingHistory,
            now: { Date(timeIntervalSince1970: 20_764 * 86_400 + 10 * 3_600) },
            ratingExplanationUrl: URL(string: "https://www.ratingscentral.com/HowItWorks.php")!,
            observeFavorites: AsyncStream { $0.finish() },
            addFavorite: { _ in },
            removeFavorite: { _ in },
            reviewVisit: visit,
            analytics: analytics
        )
    }

    /// Lets work that runs off the main actor, like a popped screen finishing its visit, complete.
    private func eventually(_ condition: () -> Bool) async {
        for _ in 0..<200 where !condition() {
            try? await Task.sleep(for: .milliseconds(10))
        }
    }

    private func settle() async {
        try? await Task.sleep(for: .milliseconds(50))
    }
}

private var history: DataResult {
    DataResultSuccess(value: RatingHistory(updates: [
        RatingUpdate(date: Kotlinx_datetimeLocalDate(year: 2026, month: 10, day: 25), name: "OÖTTV KW 43", before: Rating(points: 447, deviation: 66), after: Rating(points: 519, deviation: 86), pointChange: 72),
    ]))
}

private var unavailable: DataResult { DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }

/// Keeps what the screen told the visit. `asks` is the shared policy's answer when the screen is popped.
private final class RecordingReviewVisit: ReviewVisit, @unchecked Sendable {
    private let lock = NSLock()
    private var recorded: [String] = []
    private let asks: Bool
    private let countingTakes: Duration

    init(asks: Bool = false, countingTakes: Duration = .zero) {
        self.asks = asks
        self.countingTakes = countingTakes
    }

    var events: [String] {
        lock.withLock { recorded }
    }

    func ratingHistoryLoaded() async {
        add("loaded")
        try? await Task.sleep(for: countingTakes)
        if countingTakes > .zero { add("loaded done") }
    }

    func ratingHistoryUnavailable() {
        add("unavailable")
    }

    func leave() async -> Bool {
        add("leave")
        return asks
    }

    private func add(_ event: String) {
        lock.withLock { recorded.append(event) }
    }
}
