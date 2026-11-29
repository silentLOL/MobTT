import SwiftUI

/// The part of the share image that is the League table's own: a red card with the League and the day the table was drawn,
/// and every Team's row as the screen shows it, the marked Team's row highlighted. Drawn inside a `ShareImageFrame`.
struct LeagueTableShareCardView: View {
    let share: LeagueTableShare

    private var badge: String {
        share.highlightIsMyTeam ? String(localized: "league_detail_my_team_badge") : String(localized: "team_detail_this_team_badge")
    }

    var body: some View {
        VStack(alignment: .leading, spacing: BatSpacing.lg) {
            BatHeroCardView {
                VStack(alignment: .leading, spacing: BatSpacing.sm) {
                    BatHeroPillRowView(text: String(localized: "league_detail_standing_title"))
                    Text(share.leagueName)
                        .batTextStyle(BatTypography.title)
                        .foregroundStyle(BatColor.onHero)
                    Text(String(localized: "league_detail_table_share_as_of \(share.drawnOn.shareDayLabel(locale: .current))"))
                        .batTextStyle(BatTypography.body)
                        .foregroundStyle(BatColor.onHero)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            BatListView {
                ForEach(Array(share.standings.enumerated()), id: \.element.id) { index, row in
                    BatListRowView(
                        title: row.teamName,
                        leadingText: "\(row.position)",
                        supportingText: String(localized: "team_detail_standing_stats_label \(row.played) \(row.points)"),
                        badge: row.isThisTeam ? badge : nil,
                        isStriped: !index.isMultiple(of: 2),
                        isHighlighted: row.isThisTeam
                    )
                }
            }
        }
    }
}

#Preview("Small table") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { LeagueTableShareCardView(share: .preview(LeagueDetailPreviewData.loaded.standings.map { $0.unmarked })) }
    }
}

#Preview("Marked Team") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { LeagueTableShareCardView(share: .preview(LeagueDetailPreviewData.loaded.standings, highlightIsMyTeam: true)) }
    }
}

#Preview("Fourteen Teams") {
    let rows = (0..<14).map { index in
        StandingRowUi(id: "team-\(index)", position: index + 1, teamName: "Team \(index + 1) mit einem langen Namen", played: 22, points: 44 - index * 2, isThisTeam: index == 3)
    }
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { LeagueTableShareCardView(share: .preview(rows)) }
    }
}

private extension StandingRowUi {
    var unmarked: StandingRowUi {
        StandingRowUi(id: id, position: position, teamName: teamName, played: played, points: points, isThisTeam: false)
    }
}

private extension LeagueTableShare {
    static func preview(_ rows: [StandingRowUi], highlightIsMyTeam: Bool = false) -> LeagueTableShare {
        LeagueTableShare(
            leagueName: LeagueDetailPreviewData.loaded.leagueName,
            standings: rows,
            highlightIsMyTeam: highlightIsMyTeam,
            drawnOn: Date(timeIntervalSince1970: 1_795_000_000)
        )
    }
}
