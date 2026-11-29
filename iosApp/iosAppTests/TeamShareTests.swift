import Foundation
import Testing

@testable import MobTT

struct TeamShareTests {
    private func share(leagueName: String?) -> TeamShare {
        TeamShare(teamName: "Olympic 1", clubName: "TTC Olympic", leagueName: leagueName, standing: nil, nextFixture: nil)
    }

    @Test func theSharedTextNamesTheTeamAndItsClubInEnglish() {
        let content = share(leagueName: nil).content(locale: Locale(identifier: "en"))

        #expect(content.subject == "Olympic 1 – Team")
        #expect(content.text == "Team: Olympic 1 (TTC Olympic)")
    }

    @Test func theSharedTextAddsTheLeagueWhenThereIsOneInEnglish() {
        let content = share(leagueName: "1. Landesliga Herren").content(locale: Locale(identifier: "en"))

        #expect(content.text == "Team: Olympic 1 (TTC Olympic), 1. Landesliga Herren")
    }

    @Test func aTeamLinkEndsTheSharedText() {
        var withLink = share(leagueName: nil)
        withLink.link = "https://links.mobtt.example/t/7"

        #expect(withLink.content(locale: Locale(identifier: "en")).text == "Team: Olympic 1 (TTC Olympic)\n\nhttps://links.mobtt.example/t/7")
    }

    @Test func theSharedTextNamesTheTeamAndItsClubInGerman() {
        let content = share(leagueName: nil).content(locale: Locale(identifier: "de"))

        #expect(content.subject == "Olympic 1 – Mannschaft")
        #expect(content.text == "Mannschaft: Olympic 1 (TTC Olympic)")
    }

    @Test func theSharedTextAddsTheLeagueWhenThereIsOneInGerman() {
        let content = share(leagueName: "1. Landesliga Herren").content(locale: Locale(identifier: "de"))

        #expect(content.text == "Mannschaft: Olympic 1 (TTC Olympic), 1. Landesliga Herren")
    }

    @Test func theSharedTeamKeepsAScheduledFixtureAndItsPlaceButDropsAFreeWeek() {
        let scheduled = TeamDetailPreviewData.loaded.share
        let freeWeek = TeamDetailPreviewData.freeWeek.share

        #expect(scheduled.nextFixture == TeamDetailPreviewData.loaded.league?.nextFixture)
        #expect(scheduled.standing == StandingUi(position: 2, played: 6, points: 9))
        #expect(freeWeek.nextFixture == nil)
    }

    @MainActor
    @Test func theCardIsDrawnAtTheShareImageWidth() throws {
        let image = try #require(ShareImage.render(link: nil, scale: 2) { TeamShareCardView(share: share(leagueName: "Liga")) })

        #expect(image.size.width == ShareImage.width)
    }
}
