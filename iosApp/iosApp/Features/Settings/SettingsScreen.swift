import SwiftUI

struct SettingsRoute: View {
    @Binding var appearance: AppearanceChoice
    let onOpenLicenses: () -> Void
    let onChoosePlayer: () -> Void
    let onChooseClub: () -> Void

    @Environment(\.openURL) private var openURL
    @State private var viewModel = SettingsViewModel()

    var body: some View {
        let state = viewModel.uiState
        SettingsScreen(state: state, appearance: $appearance, onAction: viewModel.onAction)
            .onAppear { viewModel.screenShown() }
            .task { await viewModel.observe() }
            .task {
                for await event in viewModel.events {
                    switch event {
                    case .openSupportLink(let url): openURL(url)
                    case .openLicenses: onOpenLicenses()
                    case .openChoosePlayer: onChoosePlayer()
                    case .openChooseClub: onChooseClub()
                    case .openPrivacyPolicy(let url): openURL(url)
                    }
                }
            }
    }
}

struct SettingsScreen: View {
    let state: SettingsUiState
    @Binding var appearance: AppearanceChoice
    let onAction: (SettingsAction) -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                mainContent
            }
            .padding(.horizontal, BatSpacing.lg)
            .padding(.vertical, BatSpacing.lg)
            .frame(maxWidth: BatSizing.maxContentWidth)
            .frame(maxWidth: .infinity)
        }
        .batBackground()
    }

    @ViewBuilder
    private var mainContent: some View {
        BatCardView {
            VStack(alignment: .leading, spacing: BatSpacing.md) {
                SettingsChoiceRowView(
                    title: String(localized: "settings_my_player_title"),
                    value: state.myPlayerName,
                    onChooseClick: { onAction(.choosePlayerClicked) }
                )
                Divider().overlay(BatColor.border)
                SettingsChoiceRowView(
                    title: String(localized: "settings_my_club_title"),
                    value: state.myClubName,
                    onChooseClick: { onAction(.chooseClubClicked) }
                )
                Divider().overlay(BatColor.border)
                SettingsDerivedRowView(
                    title: String(localized: "settings_club_title"),
                    value: state.derivedClubName,
                    derivedFrom: state.derivedFrom
                )
                SettingsDerivedRowView(
                    title: String(localized: "settings_association_title"),
                    value: state.derivedAssociationName,
                    derivedFrom: state.derivedFrom
                )
            }
        }
        VStack(alignment: .leading, spacing: 0) {
            BatSectionHeaderView(title: String(localized: "settings_appearance_title"))
            ForEach(AppearanceChoice.allCases, id: \.self) { choice in
                BatSelectableRowView(label: String(localized: choice.label), isSelected: choice == appearance) {
                    appearance = choice
                    onAction(.appearanceSelected(choice))
                }
            }
        }
        BatToggleRowView(
            label: String(localized: "settings_usage_consent_title"),
            supportingText: String(localized: "settings_usage_consent_supporting"),
            isOn: Binding(
                get: { state.usageConsentAllowed },
                set: { onAction(.usageConsentToggled($0)) }
            )
        )
        aboutSection
    }

    private var aboutSection: some View {
        VStack(alignment: .leading, spacing: BatSpacing.md) {
            BatSectionHeaderView(title: String(localized: "settings_about_title"))
            if state.showSupportLink {
                supportRow
            }
            licensesRow
            privacyRow
            dataSourceCredit
        }
    }

    private var licensesRow: some View {
        aboutRow(title: "settings_licenses_title") { onAction(.licensesClicked) }
    }

    private var privacyRow: some View {
        aboutRow(title: "settings_privacy_title") { onAction(.privacyPolicyClicked) }
            .accessibilityHint(Text("settings_privacy_open_cd"))
            .accessibilityAddTraits(.isLink)
    }

    private var supportRow: some View {
        aboutRow(title: "settings_support_title", highlighted: true) { onAction(.supportClicked) }
            .accessibilityHint(Text("settings_support_open_cd"))
            .accessibilityAddTraits(.isLink)
    }

    private func aboutRow(
        title: LocalizedStringKey,
        highlighted: Bool = false,
        action: @escaping () -> Void
    ) -> some View {
        Button(action: action) {
            HStack(spacing: BatSpacing.md) {
                Text(title)
                    .batTextStyle(BatTypography.bodyStrong)
                    .foregroundStyle(highlighted ? BatColor.brand : BatColor.textPrimary)
                    .frame(maxWidth: .infinity, alignment: .leading)
                BatIconView(icon: .arrowForward, tint: highlighted ? BatColor.brand : BatColor.textSecondary)
            }
            .padding(.horizontal, BatSpacing.lg)
            .frame(minHeight: BatSizing.minTouchTarget)
            .background(BatColor.surface, in: BatShapes.large)
            .overlay(BatShapes.large.stroke(BatColor.border, lineWidth: BatSizing.borderThin))
            .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
    }

    private var dataSourceCredit: some View {
        Link(destination: URL(string: "https://oettv.xttv.at")!) {
            Text("settings_data_source_credit")
                .batTextStyle(BatTypography.caption)
                .foregroundStyle(BatColor.brand)
                .underline()
                .frame(maxWidth: .infinity, alignment: .leading)
        }
        .accessibilityHint(Text("settings_data_source_link_label"))
    }
}

private let chosenPlayerState = SettingsUiState(
    myPlayerName: "Michael Huber",
    derivedFrom: .player,
    derivedClubName: "TTC Olympic",
    derivedAssociationName: "WTTV"
)

#Preview("Empty") {
    @Previewable @State var appearance = AppearanceChoice.system
    SettingsScreen(state: SettingsUiState(), appearance: $appearance, onAction: { _ in })
}

private let withSupportLinkState: SettingsUiState = {
    var state = chosenPlayerState
    state.showSupportLink = true
    return state
}()

#Preview("With the coffee row") {
    @Previewable @State var appearance = AppearanceChoice.system
    SettingsScreen(state: withSupportLinkState, appearance: $appearance, onAction: { _ in })
}

#Preview("My Player, dark") {
    @Previewable @State var appearance = AppearanceChoice.dark
    SettingsScreen(state: chosenPlayerState, appearance: $appearance, onAction: { _ in })
        .preferredColorScheme(.dark)
}

#Preview("My Club") {
    @Previewable @State var appearance = AppearanceChoice.light
    SettingsScreen(
        state: SettingsUiState(
            myClubName: "Nussdorf TTC",
            derivedFrom: .club,
            derivedClubName: "Nussdorf TTC",
            derivedAssociationName: "WTTV"
        ),
        appearance: $appearance,
        onAction: { _ in }
    )
}

#Preview("Long name, 200% text") {
    @Previewable @State var appearance = AppearanceChoice.light
    SettingsScreen(
        state: SettingsUiState(
            myPlayerName: "Katharina Habsburg-Lothringen-Esterházy",
            derivedFrom: .player,
            derivedClubName: "Union Tischtennisclub St. Pölten Nord-West",
            derivedAssociationName: "NÖTTV"
        ),
        appearance: $appearance,
        onAction: { _ in }
    )
    .dynamicTypeSize(.accessibility2)
}
