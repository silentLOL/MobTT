import Shared

/// One visit to Player detail, as far as the Review prompt is concerned (ADR-0013).
protocol ReviewVisit: Sendable {
    func ratingHistoryLoaded() async

    func ratingHistoryUnavailable()

    /// Call as the screen is popped. True when the shared policy decided a review is due and published the request.
    func leave() async -> Bool
}

/// The shared policy's visit. It can only fail by being cancelled, and a cancelled visit simply asks nothing.
/// `@unchecked Sendable`: the Kotlin visit is not marked Sendable, but it locks its own state and is built to be called from any thread.
struct SharedReviewVisit: ReviewVisit, @unchecked Sendable {
    private let visit: RatingHistoryVisit

    init(visit: RatingHistoryVisit = KoinHelper.shared.startRatingHistoryVisit()) {
        self.visit = visit
    }

    func ratingHistoryLoaded() async {
        try? await visit.onRatingHistoryLoaded()
    }

    func ratingHistoryUnavailable() {
        visit.onUnavailable()
    }

    func leave() async -> Bool {
        (try? await visit.onLeave())?.boolValue ?? false
    }
}
