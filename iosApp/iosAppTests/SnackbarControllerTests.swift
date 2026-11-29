import Testing

@testable import MobTT

@MainActor
struct SnackbarControllerTests {
    private let first = SnackbarMessage(text: "first")
    private let second = SnackbarMessage(text: "second")

    /// A controller whose messages stay until `dismiss()`.
    private func makeController() -> SnackbarController {
        SnackbarController(sleep: { _ in try await Task.sleep(for: .seconds(3600)) })
    }

    @Test func showsTheFirstMessageAtOnce() {
        let controller = makeController()

        controller.show(first)

        #expect(controller.current == first)
    }

    @Test func queuesLaterMessagesInOrder() {
        let controller = makeController()
        controller.show(first)
        controller.show(second)

        #expect(controller.current == first)
        controller.dismiss()
        #expect(controller.current == second)
        controller.dismiss()
        #expect(controller.current == nil)
    }

    @Test func dropsAnIdenticalMessageWhileItIsShowing() {
        let controller = makeController()
        controller.show(first)
        controller.show(SnackbarMessage(text: "first"))

        controller.dismiss()

        #expect(controller.current == nil)
    }

    @Test func dropsAnIdenticalMessageAsTheLastWaitingOne() {
        let controller = makeController()
        controller.show(first)
        controller.show(second)
        controller.show(SnackbarMessage(text: "second"))

        controller.dismiss()
        controller.dismiss()

        #expect(controller.current == nil)
    }

    @Test func theSameMessageCanBeShownAgainOnceItIsGone() {
        let controller = makeController()
        controller.show(first)
        controller.dismiss()

        controller.show(first)

        #expect(controller.current == first)
    }

    @Test func theActionDoesNotMakeMessagesDiffer() {
        #expect(SnackbarMessage.noConnection(onRetry: {}) == SnackbarMessage.noConnection(onRetry: {}))
        #expect(SnackbarMessage.noConnection(onRetry: {}) != SnackbarMessage.noConnection(onRetry: nil))
    }

    @Test func performingTheActionRunsItAndDismisses() {
        let controller = makeController()
        var retried = false
        controller.show(.noConnection(onRetry: { retried = true }))

        controller.performAction()

        #expect(retried)
        #expect(controller.current == nil)
    }

    @Test func aMessageGoesAwayByItself() async {
        let controller = SnackbarController(sleep: { _ in })
        controller.show(first)

        await Task.yield()
        await Task.yield()

        #expect(controller.current == nil)
    }

    @Test func aMessageWithAnActionStaysLongerThanOneWithout() {
        #expect(SnackbarController.duration(for: .noConnection(onRetry: {})) > SnackbarController.duration(for: first))
    }

    @Test func aStaleTimeoutDoesNotCutTheNextMessageShort() async {
        var release: [CheckedContinuation<Void, Never>] = []
        let controller = SnackbarController(sleep: { _ in await withCheckedContinuation { release.append($0) } })
        controller.show(first)
        controller.show(second)
        await Task.yield()

        controller.dismiss()
        await Task.yield()
        release.first?.resume()
        await Task.yield()
        await Task.yield()

        #expect(controller.current == second)
    }

    @Test func showSaysWhetherTheMessageWasKept() {
        let controller = makeController()

        #expect(controller.show(first))
        #expect(!controller.show(SnackbarMessage(text: "first")))
        #expect(controller.show(second))
    }

    @Test func messagesListsWhatIsShowingThenWhatWaits() {
        let controller = makeController()
        controller.show(first)
        controller.show(second)

        #expect(controller.messages == [first, second])
    }

    @Test func aReportShowsOneSnackbarWithoutAnActionAndSendsTheEventOnce() async {
        let controller = makeController()
        let analytics = RecordingAnalyticsTracker()
        let reports = AsyncStream<Void> { continuation in
            continuation.yield()
            continuation.yield()
            continuation.finish()
        }

        await controller.showNoConnectionWhenReported(reports, analytics: analytics)

        #expect(controller.messages == [.noConnection()])
        #expect(analytics.events == [LoggedEvent("no_connection_shown", ["screen": "stale_data"])])
    }

    @Test func nothingIsShownWithoutAReport() async {
        let controller = makeController()
        let analytics = RecordingAnalyticsTracker()

        await controller.showNoConnectionWhenReported(AsyncStream<Void> { $0.finish() }, analytics: analytics)

        #expect(controller.messages.isEmpty)
        #expect(analytics.events.isEmpty)
    }
}

