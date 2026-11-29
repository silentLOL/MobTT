package at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings.models

sealed interface SettingsEvent {
    data object OpenChoosePlayer : SettingsEvent

    data object OpenChooseClub : SettingsEvent

    data object OpenLicenses : SettingsEvent

    data class OpenSupportLink(val url: String) : SettingsEvent

    data class OpenPrivacyPolicy(val url: String) : SettingsEvent
}
