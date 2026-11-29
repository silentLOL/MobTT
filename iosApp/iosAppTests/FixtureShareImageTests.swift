import Foundation
import Testing
import UIKit

@testable import MobTT

@MainActor
struct FixtureShareImageTests {
    @Test func theImageIsDrawnAtItsWidthAndGrowsWithTheMatches() throws {
        let played = FixtureDetailPreviewData.played
        let scheduled = FixtureDetailPreviewData.scheduled

        let finishedImage = try #require(render(played, link: "https://links.mobtt.example/f/464821"))
        let scheduledImage = try #require(render(scheduled, link: "https://links.mobtt.example/f/464821"))

        #expect(finishedImage.size.width == ShareImage.width)
        #expect(finishedImage.size.height > scheduledImage.size.height)
    }

    @Test func withoutALinkTheImageIsStillDrawn() {
        #expect(render(FixtureDetailPreviewData.scheduled, link: nil) != nil)
    }

    private func render(_ detail: FixtureDetailUi, link: String?) -> UIImage? {
        ShareImage.render(link: link, scale: 2) { FixtureShareCardView(detail: detail) }
    }
}
