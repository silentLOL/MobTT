import Foundation
import Testing

@testable import MobTT

struct RatingHistoryShareTests {
    private let share = RatingHistoryShare(
        playerName: "Anna Gruber",
        points: 519,
        deviation: 86,
        updates: [RatingUpdateUi(date: Date(timeIntervalSince1970: 20_751 * 86_400), name: "OÖTTV KW 43", points: 519, deviation: 86, pointChange: 72)]
    )

    @Test func aPlayerLinkEndsTheSharedText() {
        var withLink = share
        withLink.link = "https://links.mobtt.example/p/3"

        #expect(withLink.content(locale: Locale(identifier: "en")).text == "Anna Gruber: Rating 519 ±86\n\nhttps://links.mobtt.example/p/3")
    }

    @Test func theSharedTextNamesThePlayerAndTheirRatingInEnglish() {
        let content = share.content(locale: Locale(identifier: "en"))

        #expect(content.subject == "Anna Gruber – Rating history")
        #expect(content.text == "Anna Gruber: Rating 519 ±86")
    }

    @Test func theSharedTextNamesThePlayerAndTheirRatingInGerman() {
        let content = share.content(locale: Locale(identifier: "de"))

        #expect(content.subject == "Anna Gruber – Ratingverlauf")
        #expect(content.text == "Anna Gruber: Rating 519 ±86")
    }

    @MainActor
    @Test func theCardIsDrawnAtTheShareImageWidth() throws {
        let image = try #require(ShareImage.render(link: nil, scale: 2) { RatingHistoryShareCardView(share: share) })

        #expect(image.size.width == ShareImage.width)
    }
}
