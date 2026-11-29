import SwiftUI

/// The part of the share image that is the Fixture's own: the red card and every Match. Drawn inside a `ShareImageFrame`.
struct FixtureShareCardView: View {
    let detail: FixtureDetailUi

    var body: some View {
        VStack(alignment: .leading, spacing: BatSpacing.lg) {
            BatHeroCardView {
                VStack(alignment: .leading, spacing: BatSpacing.sm) {
                    BatHeroPillRowView(text: String(localized: "fixture_detail_hero_overline"))
                    VStack(alignment: .leading, spacing: BatSpacing.xs) {
                        Text(detail.homeTeamName)
                        Text(detail.awayTeamName)
                    }
                    .batTextStyle(BatTypography.title)
                    .foregroundStyle(BatColor.onHero)
                    Group {
                        if let score = detail.score {
                            Text("fixture_detail_score \(score.home) \(score.away)")
                        } else {
                            Text("fixture_detail_not_played")
                        }
                    }
                    .batTextStyle(BatTypography.display)
                    .monospacedDigit()
                    .foregroundStyle(BatColor.onHero)
                    Text(([detail.startsAt.formatted(date: .abbreviated, time: .shortened)] + [detail.venue, detail.address].compactMap { $0 }).joined(separator: "\n"))
                        .batTextStyle(BatTypography.body)
                        .foregroundStyle(BatColor.onHero)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            if detail.score != nil {
                VStack(alignment: .leading, spacing: 0) {
                    BatSectionHeaderView(title: String(localized: "fixture_detail_matches_title"))
                    if detail.matches.isEmpty {
                        Text("fixture_detail_matches_empty_body")
                            .batTextStyle(BatTypography.body)
                            .foregroundStyle(BatColor.textSecondary)
                    } else {
                        BatListView {
                            ForEach(Array(detail.matches.enumerated()), id: \.element.id) { index, row in
                                MatchRowView(row: row, isStriped: !index.isMultiple(of: 2))
                            }
                        }
                    }
                }
            }
        }
    }
}

#Preview("Finished") {
    ScrollView {
        ShareImageFrame(qrCode: ShareImage.qrCode(for: "https://links.mobtt.example/f/464821")) { FixtureShareCardView(detail: FixtureDetailPreviewData.played) }
    }
}

#Preview("Scheduled") {
    ShareImageFrame(qrCode: ShareImage.qrCode(for: "https://links.mobtt.example/f/464821")) { FixtureShareCardView(detail: FixtureDetailPreviewData.scheduled) }
}

#Preview("Sixteen Matches") {
    let played = FixtureDetailPreviewData.played
    let matches = (1...16).map { number in
        let row = played.matches[(number - 1) % played.matches.count]
        return MatchRowUi(id: number, number: number, isDoubles: row.isDoubles, homePlayers: row.homePlayers, awayPlayers: row.awayPlayers, score: row.score)
    }
    ScrollView {
        ShareImageFrame(qrCode: ShareImage.qrCode(for: "https://links.mobtt.example/f/464821")) {
            FixtureShareCardView(
                detail: FixtureDetailUi(
                    homeTeamId: played.homeTeamId, homeTeamName: played.homeTeamName,
                    awayTeamId: played.awayTeamId, awayTeamName: played.awayTeamName,
                    startsAt: played.startsAt, venue: played.venue, address: played.address,
                    score: played.score, matches: matches
                )
            )
        }
    }
}
