package at.stefanirndorfer.mobtt.feature.settings.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import at.stefanirndorfer.mobtt.feature.club.api.navigateToChooseClub
import at.stefanirndorfer.mobtt.feature.navigation.GlobalNavigator
import at.stefanirndorfer.mobtt.feature.players.api.navigateToChoosePlayer
import at.stefanirndorfer.mobtt.feature.settings.api.LicensesDestination
import at.stefanirndorfer.mobtt.feature.settings.api.SettingsDestination
import at.stefanirndorfer.mobtt.feature.settings.api.navigateToLicenses
import at.stefanirndorfer.mobtt.feature.settings.impl.presentation.licenses.LicensesRoute
import at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings.SettingsRoute

fun EntryProviderScope<NavKey>.settingsGraph(navigator: GlobalNavigator) {
    entry<SettingsDestination> {
        SettingsRoute(
            onOpenLicenses = navigator::navigateToLicenses,
            onChoosePlayer = { navigator.navigateToChoosePlayer(fromSettings = true) },
            onChooseClub = { navigator.navigateToChooseClub(fromSettings = true) },
        )
    }
    entry<LicensesDestination> {
        LicensesRoute()
    }
}
