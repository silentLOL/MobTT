package at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings.models

import at.stefanirndorfer.mobtt.feature.settings.api.Appearance

sealed interface SettingsAction {
    data class AppearanceSelected(val appearance: Appearance) : SettingsAction

    data object ChoosePlayerClicked : SettingsAction

    data object ChooseClubClicked : SettingsAction

    data class PickerQueryChanged(val query: String) : SettingsAction

    data class PickerEntryClicked(val id: String) : SettingsAction

    data object PickerBackClicked : SettingsAction

    data class UsageConsentToggled(val allowed: Boolean) : SettingsAction

    data object LicensesClicked : SettingsAction

    data object SupportClicked : SettingsAction

    data object PrivacyPolicyClicked : SettingsAction
}
