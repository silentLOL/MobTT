import Foundation

enum SettingsAction {
    case choosePlayerClicked
    case chooseClubClicked
    case appearanceSelected(AppearanceChoice)
    case usageConsentToggled(Bool)
    case supportClicked
    case licensesClicked
    case privacyPolicyClicked
}

enum SettingsEvent: Equatable {
    case openChoosePlayer
    case openChooseClub
    case openSupportLink(URL)
    case openLicenses
    case openPrivacyPolicy(URL)
}
