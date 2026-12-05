import SwiftUI

struct MySelectionView: View {
    let selection: HomeSelectionUi
    let onChooseClick: () -> Void
    let onPlayerClick: (String) -> Void
    let onClubClick: (String) -> Void
    var line: HomeLineState = .hidden
    var onFixtureClick: (String) -> Void = { _ in }

    var body: some View {
        switch selection {
        case .none:
            ChoosePromptView(onChooseClick: onChooseClick)
        case .unavailable:
            EmptyView()
        case .player(let name, let clubName, let associationName, let playerId):
            HeroView(
                overline: String(localized: "home_my_player_overline"),
                name: name,
                detail: "\(clubName) • \(associationName)",
                kind: String(localized: "home_favorite_kind_player"),
                line: line,
                onClick: { onPlayerClick(playerId) },
                onFixtureClick: onFixtureClick
            )
        case .club(let name, let associationName, let clubId):
            HeroView(
                overline: String(localized: "home_my_club_overline"),
                name: name,
                detail: associationName,
                kind: String(localized: "home_favorite_kind_club"),
                line: line,
                onClick: { onClubClick(clubId) },
                onFixtureClick: onFixtureClick
            )
        }
    }
}

private struct HeroView: View {
    let overline: String
    let name: String
    let detail: String
    let kind: String
    let line: HomeLineState
    let onClick: () -> Void
    let onFixtureClick: (String) -> Void

    var body: some View {
        // The Next Fixture panel is attached to the card's bottom edge, so the two read as one card; with no panel the card is whole.
        VStack(spacing: 0) {
            BatHeroCardView(attachedBelow: line != .hidden) {
                Button(action: onClick) {
                    VStack(alignment: .leading, spacing: BatSpacing.sm) {
                        BatHeroPillView(text: overline)
                        Text(name)
                            .batTextStyle(BatTypography.display)
                            .foregroundStyle(BatColor.onHero)
                        Text(detail)
                            .batTextStyle(BatTypography.body)
                            .foregroundStyle(BatColor.onHero)
                    }
                    .frame(maxWidth: .infinity, minHeight: BatSizing.minTouchTarget, alignment: .leading)
                    .contentShape(Rectangle())
                }
                .buttonStyle(.plain)
                .accessibilityElement(children: .ignore)
                .accessibilityLabel(Text("\(kind), \(name), \(detail)"))
                .accessibilityAddTraits(.isButton)
            }
            HeroNextFixturePanelView(state: line, onFixtureClick: onFixtureClick)
        }
    }
}

private struct ChoosePromptView: View {
    let onChooseClick: () -> Void

    var body: some View {
        BatCardView {
            VStack(alignment: .leading, spacing: BatSpacing.md) {
                Text("home_choose_title")
                    .batTextStyle(BatTypography.title)
                    .foregroundStyle(BatColor.textPrimary)
                    .accessibilityAddTraits(.isHeader)
                Text("home_choose_body")
                    .batTextStyle(BatTypography.body)
                    .foregroundStyle(BatColor.textSecondary)
                BatPrimaryButtonView(title: String(localized: "home_choose_button"), action: onChooseClick)
            }
        }
    }
}

private let previewLine = HomeFixtureLineUi(
    next: .scheduled(opponentName: "SK VÖEST Wien 1", startsAt: Date(timeIntervalSince1970: 1_800_000_000), venue: nil, isHome: true),
    fixtureId: "f1",
    teamName: "Olympic 1",
    clubName: nil
)

#Preview("Next Fixture") {
    BatPreviewMatrix {
        VStack(spacing: BatSpacing.lg) {
            MySelectionView(
                selection: .club(name: "Nussdorf TTC", associationName: "WTTV", clubId: "c1"),
                onChooseClick: {},
                onPlayerClick: { _ in },
                onClubClick: { _ in },
                line: .loaded(previewLine)
            )
            MySelectionView(
                selection: .club(name: "Nussdorf TTC", associationName: "WTTV", clubId: "c1"),
                onChooseClick: {},
                onPlayerClick: { _ in },
                onClubClick: { _ in },
                line: .loaded(HomeFixtureLineUi(next: .freeWeek, fixtureId: nil, teamName: nil, clubName: nil))
            )
            MySelectionView(
                selection: .player(name: "Michael Huber", clubName: "TTC Olympic", associationName: "WTTV", playerId: "p1"),
                onChooseClick: {},
                onPlayerClick: { _ in },
                onClubClick: { _ in },
                line: .loading
            )
        }
    }
}

#Preview {
    BatPreviewMatrix {
        VStack(spacing: BatSpacing.lg) {
            MySelectionView(selection: .none, onChooseClick: {}, onPlayerClick: { _ in }, onClubClick: { _ in })
            MySelectionView(
                selection: .player(name: "Michael Huber", clubName: "TTC Olympic", associationName: "WTTV", playerId: "p1"),
                onChooseClick: {},
                onPlayerClick: { _ in },
                onClubClick: { _ in }
            )
            MySelectionView(
                selection: .club(name: "Nussdorf TTC", associationName: "WTTV", clubId: "c1"),
                onChooseClick: {},
                onPlayerClick: { _ in },
                onClubClick: { _ in }
            )
            MySelectionView(
                selection: .player(
                    name: "Katharina Habsburg-Lothringen-Esterházy",
                    clubName: "Union Tischtennisclub St. Pölten Nord-West",
                    associationName: "NÖTTV",
                    playerId: "p2"
                ),
                onChooseClick: {},
                onPlayerClick: { _ in },
                onClubClick: { _ in }
            )
        }
    }
}
