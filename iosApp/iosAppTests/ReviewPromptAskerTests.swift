import Foundation
import Testing

@testable import MobTT

@MainActor
struct ReviewPromptAskerTests {
    @Test func asksOnceAfterTheDelay() async {
        let log = Log()
        let requests = AsyncStream<Void> { continuation in
            continuation.yield()
            continuation.finish()
        }

        await askForReviews(requests, after: .seconds(1), sleep: { log.add("sleep \($0)") }, ask: { log.add("ask") })

        #expect(log.entries == ["sleep 1.0 seconds", "ask"])
    }

    @Test func asksForEachRequest() async {
        let log = Log()
        let requests = AsyncStream<Void> { continuation in
            continuation.yield()
            continuation.yield()
            continuation.finish()
        }

        await askForReviews(requests, sleep: { _ in }, ask: { log.add("ask") })

        #expect(log.entries == ["ask", "ask"])
    }

    @Test func aWaitThatIsCancelledDropsTheRequest() async {
        let log = Log()
        let requests = AsyncStream<Void> { continuation in
            continuation.yield()
            continuation.finish()
        }

        await askForReviews(requests, sleep: { _ in throw CancellationError() }, ask: { log.add("ask") })

        #expect(log.entries.isEmpty)
    }

    @Test func nothingIsAskedWithoutARequest() async {
        let log = Log()
        let requests = AsyncStream<Void> { $0.finish() }

        await askForReviews(requests, sleep: { _ in log.add("sleep") }, ask: { log.add("ask") })

        #expect(log.entries.isEmpty)
    }
}

private final class Log: @unchecked Sendable {
    private let lock = NSLock()
    private var recorded: [String] = []

    var entries: [String] {
        lock.withLock { recorded }
    }

    func add(_ entry: String) {
        lock.withLock { recorded.append(entry) }
    }
}
