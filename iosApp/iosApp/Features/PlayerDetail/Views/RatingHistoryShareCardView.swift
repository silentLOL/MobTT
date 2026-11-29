import SwiftUI

/// The part of the share image that is the Rating history's own: a red card with the Player, their current Rating and the
/// dates the chart covers, and the chart itself as it is on screen. Drawn inside a `ShareImageFrame`.
struct RatingHistoryShareCardView: View {
    let share: RatingHistoryShare

    var body: some View {
        VStack(alignment: .leading, spacing: BatSpacing.lg) {
            BatHeroCardView {
                VStack(alignment: .leading, spacing: BatSpacing.sm) {
                    BatHeroPillRowView(text: String(localized: "player_detail_rating_history_title"))
                    Text(share.playerName)
                        .batTextStyle(BatTypography.title)
                        .foregroundStyle(BatColor.onHero)
                    Text(verbatim: "\(share.points) ±\(share.deviation)")
                        .batTextStyle(BatTypography.display)
                        .monospacedDigit()
                        .foregroundStyle(BatColor.onHero)
                    Text(dateRange)
                        .batTextStyle(BatTypography.body)
                        .foregroundStyle(BatColor.onHero)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
            }
            BatRatingChart(
                points: share.updates.map { BatChartPoint(date: $0.date, value: Double($0.points), low: Double($0.points - $0.deviation), high: Double($0.points + $0.deviation)) },
                accessibilityText: String(localized: "player_detail_rating_history_title"),
                showDots: share.updates.count <= batChartMaxDots
            )
        }
    }

    /// The first and the last day the chart covers; one day when there is only one.
    private var dateRange: String {
        let days = [share.updates.first, share.updates.last].compactMap { $0?.date.dayLabel }
        return days.count == 2 && days[0] != days[1] ? days.joined(separator: " – ") : days.first ?? ""
    }
}

#Preview("Ten updates") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { RatingHistoryShareCardView(share: .preview(PlayerDetailPreviewData.ratingHistory.updates)) }
    }
}

#Preview("One update") {
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { RatingHistoryShareCardView(share: .preview(Array(PlayerDetailPreviewData.ratingHistory.updates.prefix(1)))) }
    }
}

#Preview("Eighty updates") {
    let first = PlayerDetailPreviewData.ratingHistory.updates[0]
    let updates = (0..<80).map { week in
        RatingUpdateUi(date: first.date.addingTimeInterval(Double(week) * 7 * 86_400), name: first.name, points: 500 + week * 3, deviation: 70, pointChange: 3)
    }
    BatPreviewMatrix {
        ShareImageFrame(qrCode: nil) { RatingHistoryShareCardView(share: .preview(updates)) }
    }
}

private extension RatingHistoryShare {
    static func preview(_ updates: [RatingUpdateUi]) -> RatingHistoryShare {
        RatingHistoryShare(playerName: "Anna Gruber", points: updates.last?.points ?? 0, deviation: updates.last?.deviation ?? 0, updates: updates)
    }
}
