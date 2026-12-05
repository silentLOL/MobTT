import SwiftUI

/// How a Next Fixture is drawn: the full detail form of the Team and Club screens, or the compact line of a Home card.
enum NextFixtureStyle {
    case detail
    /// Opponent with home or away, then date and time. `context` names the Team (and Club) a Club or Player card's line belongs to.
    /// `onHero` draws it light on the dark hero card.
    case compact(context: String? = nil, onHero: Bool = false)
}

struct NextFixtureView: View {
    let nextFixture: NextFixtureUi
    var style: NextFixtureStyle = .detail

    var body: some View {
        switch style {
        case .detail:
            DetailForm(nextFixture: nextFixture)
        case .compact(let context, let onHero):
            CompactForm(nextFixture: nextFixture, context: context, onHero: onHero)
        }
    }
}

extension NextFixtureUi {
    /// "Home vs. X" or "Away at X"; a free week is its own title.
    var pairing: String {
        switch self {
        case .freeWeek: String(localized: "club_free_week_title")
        case .scheduled(let opponentName, _, _, let isHome):
            isHome ? String(localized: "club_fixture_home_label \(opponentName)") : String(localized: "club_fixture_away_label \(opponentName)")
        }
    }

    var whenText: String? {
        switch self {
        case .freeWeek: nil
        case .scheduled(_, let startsAt, _, _): startsAt.formatted(date: .abbreviated, time: .shortened)
        }
    }
}

private struct DetailForm: View {
    let nextFixture: NextFixtureUi

    var body: some View {
        VStack(alignment: .leading, spacing: BatSpacing.xs) {
            Text("club_next_fixture_overline")
                .textCase(.uppercase)
                .batTextStyle(BatTypography.overline)
                .foregroundStyle(BatColor.textTertiary)
            switch nextFixture {
            case .freeWeek:
                Text("club_free_week_title")
                    .batTextStyle(BatTypography.bodyStrong)
                    .foregroundStyle(BatColor.textPrimary)
                Text("club_free_week_body")
                    .batTextStyle(BatTypography.body)
                    .foregroundStyle(BatColor.textSecondary)
            case .scheduled(_, let startsAt, let venue, _):
                Text(nextFixture.pairing)
                    .batTextStyle(BatTypography.bodyStrong)
                    .foregroundStyle(BatColor.textPrimary)
                DetailRowView(icon: .calendar, text: startsAt.formatted(date: .abbreviated, time: .shortened))
                if let venue {
                    DetailRowView(icon: .location, text: venue)
                }
            }
        }
    }
}

private struct CompactForm: View {
    let nextFixture: NextFixtureUi
    let context: String?
    let onHero: Bool

    var body: some View {
        VStack(alignment: .leading, spacing: BatSpacing.xs) {
            Text("club_next_fixture_overline")
                .textCase(.uppercase)
                .batTextStyle(BatTypography.overline)
                .foregroundStyle(onHero ? BatColor.onHeroMuted : BatColor.textTertiary)
            if let context {
                Text(context)
                    .batTextStyle(BatTypography.caption)
                    .foregroundStyle(onHero ? BatColor.onHeroMuted : BatColor.textSecondary)
            }
            Text(nextFixture.pairing)
                .batTextStyle(BatTypography.bodyStrong)
                .foregroundStyle(onHero ? BatColor.onHero : BatColor.textPrimary)
            if let whenText = nextFixture.whenText {
                Text(whenText)
                    .batTextStyle(BatTypography.caption)
                    .foregroundStyle(onHero ? BatColor.onHeroMuted : BatColor.textSecondary)
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

/// The shape of a compact line while it loads.
struct NextFixtureSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(alignment: .leading, spacing: BatSpacing.xs) {
                BatSkeletonLineView(widthFraction: 0.3)
                BatSkeletonLineView(widthFraction: 0.7)
                BatSkeletonLineView(widthFraction: 0.5)
            }
        }
    }
}

private struct DetailRowView: View {
    let icon: BatIcon
    let text: String

    var body: some View {
        HStack(spacing: BatSpacing.sm) {
            BatIconView(icon: icon, size: BatSizing.iconSmall)
            Text(text)
                .batTextStyle(BatTypography.body)
                .foregroundStyle(BatColor.textSecondary)
        }
    }
}

#Preview {
    let kickoff = Date(timeIntervalSince1970: 1_800_000_000)
    BatPreviewMatrix {
        VStack(alignment: .leading, spacing: BatSpacing.lg) {
            NextFixtureView(nextFixture: .scheduled(opponentName: "SK VÖEST Wien 1", startsAt: kickoff, venue: "Sporthalle Olympic", isHome: true))
            NextFixtureView(nextFixture: .scheduled(opponentName: "SK VÖEST Wien 1", startsAt: kickoff, venue: nil, isHome: false))
            NextFixtureView(nextFixture: .freeWeek)
            NextFixtureView(
                nextFixture: .scheduled(opponentName: "SK VÖEST Wien 1", startsAt: kickoff, venue: nil, isHome: true),
                style: .compact(context: "Team Olympic 1")
            )
            NextFixtureView(nextFixture: .freeWeek, style: .compact())
            NextFixtureSkeletonView(loadingLabel: "Loading")
        }
    }
}
