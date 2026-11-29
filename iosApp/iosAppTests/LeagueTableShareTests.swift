import Foundation
import Testing

@testable import MobTT

struct LeagueTableShareTests {
    private let share = LeagueTableShare(
        leagueName: "1. Landesliga Herren",
        standings: [StandingRowUi(id: "t1", position: 1, teamName: "Olympic 1", played: 6, points: 10, isThisTeam: true)],
        highlightIsMyTeam: false,
        drawnOn: Calendar.current.date(from: DateComponents(year: 2026, month: 11, day: 29, hour: 12))!
    )

    @Test func theSharedTextNamesTheLeagueAndWhenTheTableWasDrawnInEnglish() {
        let content = share.content(locale: Locale(identifier: "en"))

        #expect(content.subject == "1. Landesliga Herren – League table")
        #expect(content.text == "League table: 1. Landesliga Herren, as of Nov 29, 2026")
    }

    @Test func aLeagueLinkEndsTheSharedText() {
        var withLink = share
        withLink.link = "https://links.mobtt.example/l/9"

        #expect(withLink.content(locale: Locale(identifier: "en")).text == "League table: 1. Landesliga Herren, as of Nov 29, 2026\n\nhttps://links.mobtt.example/l/9")
    }

    @Test func theSharedTextNamesTheLeagueAndWhenTheTableWasDrawnInGerman() {
        let content = share.content(locale: Locale(identifier: "de"))

        #expect(content.subject == "1. Landesliga Herren – Ligatabelle")
        #expect(content.text == "Ligatabelle: 1. Landesliga Herren, Stand 29.11.2026")
    }

    @MainActor
    @Test func theCardIsDrawnAtTheShareImageWidth() throws {
        let image = try #require(ShareImage.render(link: nil, scale: 2) { LeagueTableShareCardView(share: share) })

        #expect(image.size.width == ShareImage.width)
    }
}
