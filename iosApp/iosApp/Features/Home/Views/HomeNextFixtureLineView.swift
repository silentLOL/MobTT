import SwiftUI

/// The Next Fixture line of a Home card: a skeleton while it loads, nothing when it is hidden. A scheduled Fixture is its own
/// button, separate from the card, that opens the Fixture; a free week is plain text.
struct HomeNextFixtureLineView: View {
    let state: HomeLineState
    var onHero = false
    let onFixtureClick: (String) -> Void

    var body: some View {
        switch state {
        case .hidden:
            EmptyView()
        case .loading:
            NextFixtureSkeletonView(loadingLabel: String(localized: "home_next_fixture_loading_cd"))
        case .loaded(let line):
            loaded(line)
        }
    }

    @ViewBuilder
    private func loaded(_ line: HomeFixtureLineUi) -> some View {
        let form = NextFixtureView(nextFixture: line.next, style: .compact(context: line.context, onHero: onHero))
            .frame(minHeight: BatSizing.minTouchTarget, alignment: .leading)
        if let fixtureId = line.fixtureId {
            Button { onFixtureClick(fixtureId) } label: { form.contentShape(Rectangle()) }
                .buttonStyle(.plain)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(Text("home_next_fixture_button_cd \(line.summary)"))
                .accessibilityAddTraits(.isButton)
        } else {
            form
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(Text(line.summary))
        }
    }
}

private extension HomeFixtureLineUi {
    /// The Club and Team the line belongs to, on one line, or nil when the card is a Team.
    var context: String? {
        let parts = [
            clubName.map { String(localized: "home_next_fixture_club_label \($0)") },
            teamName.map { String(localized: "home_next_fixture_team_label \($0)") },
        ].compactMap { $0 }
        return parts.isEmpty ? nil : parts.joined(separator: " · ")
    }

    /// What VoiceOver reads: Next Fixture, who it belongs to, the pairing and when.
    var summary: String {
        [String(localized: "club_next_fixture_overline"), context, next.pairing, next.whenText]
            .compactMap { $0 }
            .joined(separator: ", ")
    }
}

#Preview {
    let kickoff = Date(timeIntervalSince1970: 1_800_000_000)
    let scheduled = HomeFixtureLineUi(
        next: .scheduled(opponentName: "SK VÖEST Wien 1", startsAt: kickoff, venue: nil, isHome: true),
        fixtureId: "f1",
        teamName: "Olympic 1",
        clubName: nil
    )
    BatPreviewMatrix {
        VStack(alignment: .leading, spacing: BatSpacing.lg) {
            HomeNextFixtureLineView(state: .loaded(scheduled), onFixtureClick: { _ in })
            HomeNextFixtureLineView(
                state: .loaded(HomeFixtureLineUi(next: .freeWeek, fixtureId: nil, teamName: nil, clubName: nil)),
                onFixtureClick: { _ in }
            )
            HomeNextFixtureLineView(state: .loading, onFixtureClick: { _ in })
            HomeNextFixtureLineView(
                state: .loaded(HomeFixtureLineUi(
                    next: .scheduled(
                        opponentName: "Union Tischtennisclub St. Pölten Nord-West 1",
                        startsAt: kickoff,
                        venue: nil,
                        isHome: false
                    ),
                    fixtureId: "f2",
                    teamName: "Union Tischtennisclub St. Pölten Nord-West 1",
                    clubName: "Union Tischtennisclub St. Pölten Nord-West"
                )),
                onFixtureClick: { _ in }
            )
            BatHeroCardView {
                HomeNextFixtureLineView(state: .loaded(scheduled), onHero: true, onFixtureClick: { _ in })
                HomeNextFixtureLineView(state: .loading, onHero: true, onFixtureClick: { _ in })
            }
        }
    }
}
