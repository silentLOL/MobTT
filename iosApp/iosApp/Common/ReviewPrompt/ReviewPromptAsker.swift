import Shared
import StoreKit
import SwiftUI

/// Waits a moment after each request, then calls `ask`, so the system's review appears on the screen the user returned to and not during the transition. Ends when [requests] ends or the calling task is cancelled; cancelling during the wait drops that request.
func askForReviews<Requests: AsyncSequence>(
    _ requests: Requests,
    after delay: Duration = .seconds(1),
    sleep: @Sendable (Duration) async throws -> Void = { try await Task.sleep(for: $0) },
    ask: @MainActor () -> Void
) async {
    do {
        for try await _ in requests {
            try await sleep(delay)
            await ask()
        }
    } catch {
        // Only cancellation can end the wait, and the request it dropped was already counted.
    }
}

private struct AsksForReviews: ViewModifier {
    @Environment(\.requestReview) private var requestReview
    @Environment(\.scenePhase) private var scenePhase

    func body(content: Content) -> some View {
        // Keyed on the scene phase, so the task is cancelled, and a pending request dropped, when the app leaves the foreground.
        content.task(id: scenePhase) {
            guard scenePhase == .active else { return }
            await askForReviews(KoinHelper.shared.reviewPromptRequests(), ask: { requestReview() })
        }
    }
}

extension View {
    /// Asks the system for an App Store review whenever the shared policy publishes a request, while the app is in the foreground.
    func asksForReviews() -> some View {
        modifier(AsksForReviews())
    }
}
