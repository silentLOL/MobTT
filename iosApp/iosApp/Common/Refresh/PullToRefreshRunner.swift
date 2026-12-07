import Foundation
import OSLog
import Shared

/// How a Refresh ended. A Refresh that read nothing new but did not fail is `refreshed`.
enum RefreshOutcome {
    case refreshed
    case noConnection
    case failed
}

extension DataResult {
    /// The part of a Refresh's outcome this read decides; nil when it succeeded.
    var refreshFailure: RefreshOutcome? {
        switch onEnum(of: self) {
        case .success: nil
        case .noConnection: .noConnection
        case .unavailable: .failed
        }
    }
}

extension Sequence where Element == RefreshOutcome {
    /// `noConnection` wins over `failed` so the user is told about the connection once; `refreshed` when nothing failed.
    var combined: RefreshOutcome {
        var outcome = RefreshOutcome.refreshed
        for each in self {
            if each == .noConnection { return .noConnection }
            if each == .failed { outcome = .failed }
        }
        return outcome
    }
}

/// Runs the user's pull to refresh for one screen (ADR-0016). It ignores a pull while one is running, reports the
/// outcome (analytics, a log line and, on failure, one snackbar) and returns only when the Refresh is over, so the
/// native spinner of `.refreshable` ends at the right moment. A no-connection failure shows the existing "No internet
/// connection" snackbar, any other failure "Couldn't refresh". `onRetry` of `run` is what the no-connection snackbar's action runs.
@MainActor
final class PullToRefreshRunner {
    private(set) var isRunning = false

    private let screen: String
    private let analytics: any AnalyticsTracker
    private let snackbar: SnackbarController
    private let logger = Logger(subsystem: Bundle.main.bundleIdentifier ?? "MobTT", category: "PullToRefresh")

    init(screen: String, analytics: any AnalyticsTracker, snackbar: SnackbarController) {
        self.screen = screen
        self.analytics = analytics
        self.snackbar = snackbar
    }

    /// Runs `work`, which reads fresh data and applies it. `setRefreshing` tells the screen's state when the Refresh starts and ends.
    func run(onRetry: @escaping () -> Void, setRefreshing: (Bool) -> Void, work: @escaping () async -> RefreshOutcome) async {
        guard !isRunning else { return }
        isRunning = true
        setRefreshing(true)
        logger.info("Pull to refresh on \(self.screen, privacy: .public)")
        // Unstructured, so SwiftUI cancelling the `.refreshable` task does not cancel the reads half way.
        let outcome = await Task { await work() }.value
        isRunning = false
        setRefreshing(false)
        switch outcome {
        case .refreshed:
            analytics.pullToRefresh(screen: screen, success: true)
        case .noConnection:
            logger.error("Pull to refresh on \(self.screen, privacy: .public) failed: no connection")
            analytics.pullToRefresh(screen: screen, success: false)
            if snackbar.show(.noConnection(onRetry: onRetry)) {
                analytics.noConnectionShown(screen: screen)
            }
        case .failed:
            logger.error("Pull to refresh on \(self.screen, privacy: .public) failed: data unavailable")
            analytics.pullToRefresh(screen: screen, success: false)
            snackbar.show(.refreshFailed())
        }
    }
}
