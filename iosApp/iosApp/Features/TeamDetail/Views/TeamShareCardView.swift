import SwiftUI

/// The part of the share image that is the Team's own: a red card with its name and Club, and a card with its League,
/// its place and its next Fixture, each left out when absent. Drawn inside a `ShareImageFrame`.
struct TeamShareCardView: View {
    let share: TeamShare

    var body: some View {
        VStack(alignment: .leading, spacing: BatSpacing.lg) {
            BatHeroCardView {
                VStack(alignment: .leading, spacing: BatSpacing.sm) {
                    BatHeroPillRowView(text: String(localized: "team_detail_hero_overline"))
                    Text(share.teamName)
                        .batTextStyle(BatTypography.display)
                        .foregroundStyle(BatColor.onHero)
                    Text(share.clubName)
                        .batTextStyle(BatTypography.body)
                        .foregroundStyle(BatColor.onHero)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            if share.leagueName != nil || share.nextFixture != nil {
                BatCardView {
                    VStack(alignment: .leading, spacing: BatSpacing.md) {
                        if let leagueName = share.leagueName {
                            leagueView(leagueName)
                        }
                        if share.leagueName != nil, share.nextFixture != nil {
                            Divider().overlay(BatColor.border)
                        }
                        if let nextFixture = share.nextFixture {
                            NextFixtureView(nextFixture: nextFixture)
                        }
                    }
                }
            }
        }
    }

    private func leagueView(_ leagueName: String) -> some View {
        VStack(alignment: .leading, spacing: 0) {
            Text(leagueName)
                .batTextStyle(BatTypography.title)
                .foregroundStyle(BatColor.textPrimary)
            if let standing = share.standing {
                Text("club_team_standing_label \(standing.position) \(standing.played) \(standing.points)")
                    .batTextStyle(BatTypography.body)
                    .foregroundStyle(BatColor.textSecondary)
            }
        }
    }
}

#Preview("With next Fixture") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { TeamShareCardView(share: TeamDetailPreviewData.loaded.share) }
    }
}

#Preview("Without next Fixture") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { TeamShareCardView(share: TeamDetailPreviewData.freeWeek.share) }
    }
}

#Preview("Without place") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) {
            TeamShareCardView(share: TeamShare(teamName: "TTC Olympic 1", clubName: "TTC Olympic", leagueName: "1. Landesliga Herren", standing: nil, nextFixture: nil))
        }
    }
}

#Preview("Name only") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { TeamShareCardView(share: TeamDetailPreviewData.noLeague.share) }
    }
}

#Preview("Long names") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { TeamShareCardView(share: TeamDetailPreviewData.longNames.share) }
    }
}
