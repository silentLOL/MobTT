import SwiftUI

/// The Next Fixture panel directly beneath the hero card: the Team detail's `NextFixtureView` on a surface card, with the bottom
/// corners rounded so it and the hero (`BatHeroCardView(attachedBelow: true)`) read as one card. A Club or Player hero names the
/// Team (and Club) the Fixture belongs to in a caption above it. The panel is part of the hero card, so a tap on it does what a
/// tap on the hero does (`onClick`), also on a free week. Nothing is drawn while the line is hidden.
struct HeroNextFixturePanelView: View {
    let state: HomeLineState
    let onClick: () -> Void

    private let shape = UnevenRoundedRectangle(bottomLeadingRadius: 24, bottomTrailingRadius: 24, style: .continuous)

    var body: some View {
        switch state {
        case .hidden:
            EmptyView()
        case .loading:
            panel {
                NextFixtureSkeletonView(loadingLabel: String(localized: "home_next_fixture_loading_cd"))
            }
        case .loaded(let line):
            loaded(line)
        }
    }

    @ViewBuilder
    private func loaded(_ line: HomeFixtureLineUi) -> some View {
        let content = VStack(alignment: .leading, spacing: BatSpacing.xs) {
            if let context = line.context {
                Text(context)
                    .batTextStyle(BatTypography.caption)
                    .foregroundStyle(BatColor.textSecondary)
            }
            NextFixtureView(nextFixture: line.next)
        }
        .frame(maxWidth: .infinity, minHeight: BatSizing.minTouchTarget, alignment: .leading)
        panel {
            Button(action: onClick) { content.contentShape(Rectangle()) }
                .buttonStyle(.plain)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(line.fixtureId == nil ? Text(line.summary) : Text("home_next_fixture_button_cd \(line.summary)"))
                .accessibilityAddTraits(.isButton)
        }
    }

    private func panel(@ViewBuilder _ content: () -> some View) -> some View {
        content()
            .padding(BatSpacing.lg)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(BatColor.surface, in: shape)
            .overlay(shape.stroke(BatColor.border, lineWidth: BatSizing.borderThin))
    }
}

#Preview {
    let kickoff = Date(timeIntervalSince1970: 1_800_000_000)
    func scheduled(team: String?, club: String?, opponent: String = "SK VÖEST Wien 1") -> HomeLineState {
        .loaded(HomeFixtureLineUi(
            next: .scheduled(opponentName: opponent, startsAt: kickoff, venue: "Sporthalle Olympic", isHome: true),
            fixtureId: "f1",
            teamName: team,
            clubName: club
        ))
    }
    func hero(_ state: HomeLineState) -> some View {
        VStack(spacing: 0) {
            BatHeroCardView(attachedBelow: state != .hidden) {
                Text("Nussdorf TTC")
                    .batTextStyle(BatTypography.display)
                    .foregroundStyle(BatColor.onHero)
            }
            HeroNextFixturePanelView(state: state, onClick: {})
        }
    }
    return BatPreviewMatrix {
        VStack(spacing: BatSpacing.lg) {
            hero(scheduled(team: nil, club: nil))
            hero(scheduled(team: "Olympic 1", club: nil))
            hero(scheduled(team: "Olympic 1", club: "TTC Olympic"))
            hero(.loaded(HomeFixtureLineUi(next: .freeWeek, fixtureId: nil, teamName: nil, clubName: nil)))
            hero(.loading)
            hero(.hidden)
            hero(scheduled(
                team: "Union Tischtennisclub St. Pölten Nord-West 1",
                club: "Union Tischtennisclub St. Pölten Nord-West",
                opponent: "Union Tischtennisclub St. Pölten Nord-West 1"
            ))
        }
    }
}
