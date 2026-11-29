package at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings.models

import at.stefanirndorfer.mobtt.feature.settings.api.Appearance

enum class DerivedFrom {
    NONE,
    PLAYER,
    CLUB,
}

/**
 * [myPlayerName] and [myClubName] are the user's choice; the Club and Association are derived and never edited.
 * [showSupportLink] is whether a tip page is set: without one there is no "Buy me a coffee" row.
 */
data class SettingsUiState(
    val appearance: Appearance = Appearance.SYSTEM,
    val usageConsentAllowed: Boolean = false,
    val myPlayerName: String? = null,
    val myClubName: String? = null,
    val derivedFrom: DerivedFrom = DerivedFrom.NONE,
    val derivedClubName: String? = null,
    val derivedAssociationName: String? = null,
    val showSupportLink: Boolean = false,
)
