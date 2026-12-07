import Observation

/// A message for the app-wide snackbar. Two messages are equal when they say the same thing; the `onAction` they run does
/// not count, so a repeat of the same message from the same screen is recognised and dropped.
struct SnackbarMessage: Equatable {
    var text: String
    var variant: BatSnackbarVariant = .info
    var actionLabel: String?
    var onAction: (() -> Void)?

    static func == (lhs: SnackbarMessage, rhs: SnackbarMessage) -> Bool {
        lhs.text == rhs.text && lhs.variant == rhs.variant && lhs.actionLabel == rhs.actionLabel
    }

    /// The device has no internet connection; `onRetry` runs the same reload as the screen's own retry.
    static func noConnection(onRetry: (() -> Void)? = nil) -> SnackbarMessage {
        SnackbarMessage(
            text: String(localized: "core_snackbar_no_connection"),
            variant: .error,
            actionLabel: onRetry == nil ? nil : String(localized: "core_section_retry_button"),
            onAction: onRetry
        )
    }
}

extension SnackbarMessage {
    /// A user's pull to refresh failed for a reason other than having no connection; the old content stays.
    static func refreshFailed() -> SnackbarMessage {
        SnackbarMessage(text: String(localized: "core_snackbar_refresh_failed"), variant: .error)
    }
}

/// The app-wide queue of snackbar messages (ADR-0015). Any ViewModel calls `show`; the shell's host renders `current`.
/// A message equal to the one on screen, or to the last one waiting, is dropped, so several sections failing together,
/// or a retry that fails again while the message is still up, produce one snackbar.
@MainActor
@Observable
final class SnackbarController {
    static let shared = SnackbarController()

    /// How long a message stays: an action keeps it longer, so it can be read and used.
    static func duration(for message: SnackbarMessage) -> Duration {
        message.actionLabel == nil ? .seconds(4) : .seconds(10)
    }

    private(set) var current: SnackbarMessage?
    @ObservationIgnored private var waiting: [SnackbarMessage] = []
    @ObservationIgnored private var timeout: Task<Void, Never>?
    /// Counts messages shown, so a timeout that wakes after its message is gone cannot cut the next one short.
    @ObservationIgnored private var generation = 0
    @ObservationIgnored private let sleep: (Duration) async throws -> Void

    init(sleep: @escaping (Duration) async throws -> Void = { try await Task.sleep(for: $0) }) {
        self.sleep = sleep
    }

    /// What is on screen first, then what waits.
    var messages: [SnackbarMessage] {
        (current.map { [$0] } ?? []) + waiting
    }

    /// Queues `message`; false when it was dropped as a repeat of the one showing or the last one waiting.
    @discardableResult
    func show(_ message: SnackbarMessage) -> Bool {
        guard message != current, message != waiting.last else { return false }
        if current == nil {
            present(message)
        } else {
            waiting.append(message)
        }
        return true
    }

    /// The user used the action: it runs, and the message goes.
    func performAction() {
        let action = current?.onAction
        dismiss()
        action?()
    }

    /// The message was dismissed or timed out; the next waiting one, if any, takes its place.
    func dismiss() {
        timeout?.cancel()
        timeout = nil
        current = nil
        if !waiting.isEmpty {
            present(waiting.removeFirst())
        }
    }

    private func present(_ message: SnackbarMessage) {
        current = message
        generation += 1
        let shown = generation
        let duration = Self.duration(for: message)
        timeout = Task { [weak self, sleep] in
            do {
                try await sleep(duration)
            } catch {
                return
            }
            guard let self, shown == self.generation else { return }
            self.dismiss()
        }
    }
}

extension SnackbarController {
    /// Says "No internet connection" each time the data sources report that a refresh failed behind cached data, so the
    /// user who sees old data learns why it is not fresh. The message has no Retry: the screen shows data and refreshes
    /// only when it is opened again. Runs until the calling task is cancelled.
    func showNoConnectionWhenReported<Reports: AsyncSequence>(_ reports: Reports, analytics: any AnalyticsTracker) async where Reports.Failure == Never {
        for await _ in reports {
            if show(.noConnection()) {
                analytics.noConnectionShown(screen: AnalyticsScreen.staleData)
            }
        }
    }
}

