package at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsScreen
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsSetting
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsSource
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.NoOpAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.consentChanged
import at.stefanirndorfer.mobtt.core.analytics.privacyPolicyOpened
import at.stefanirndorfer.mobtt.core.analytics.screenView
import at.stefanirndorfer.mobtt.core.analytics.settingChanged
import at.stefanirndorfer.mobtt.core.analytics.supportLinkOpened
import at.stefanirndorfer.mobtt.core.ui.catchUnavailable
import at.stefanirndorfer.mobtt.domain.user.ObserveUsageConsentUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.SetUsageConsentUseCase
import at.stefanirndorfer.mobtt.domain.user.SupportLink
import at.stefanirndorfer.mobtt.domain.user.UsageConsent
import at.stefanirndorfer.mobtt.domain.user.UserContext
import at.stefanirndorfer.mobtt.feature.settings.api.Appearance
import at.stefanirndorfer.mobtt.feature.settings.api.AppearanceRepository
import at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings.models.DerivedFrom
import at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings.models.SettingsAction
import at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings.models.SettingsEvent
import at.stefanirndorfer.mobtt.feature.settings.impl.presentation.settings.models.SettingsUiState
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class SettingsViewModel(
    private val appearanceRepository: AppearanceRepository,
    observeUserContext: ObserveUserContextUseCase,
    observeUsageConsent: ObserveUsageConsentUseCase,
    private val setUsageConsent: SetUsageConsentUseCase,
    private val supportLink: SupportLink,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    init {
        analytics.screenView(AnalyticsScreen.SETTINGS)
    }

    val uiState: StateFlow<SettingsUiState> = combine(
        appearanceRepository.observeAppearance(),
        // My Player and My Club resolve through XTTV; when it is unreachable they read as unset instead of crashing.
        observeUserContext().catchUnavailable(UserContext.None),
        observeUsageConsent(),
    ) { appearance, userContext, consent ->
        userContext.toUiState(appearance).copy(
            usageConsentAllowed = consent == UsageConsent.ALLOWED,
            showSupportLink = supportLink.url != null,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS), SettingsUiState())

    private val eventChannel = Channel<SettingsEvent>()
    val events: Flow<SettingsEvent> = eventChannel.receiveAsFlow()

    fun onAction(action: SettingsAction) {
        when (action) {
            is SettingsAction.AppearanceSelected -> viewModelScope.launch {
                appearanceRepository.saveAppearance(action.appearance)
                analytics.settingChanged(AnalyticsSetting.APPEARANCE, action.appearance.name.lowercase())
            }
            is SettingsAction.UsageConsentToggled -> viewModelScope.launch {
                setUsageConsent(action.allowed)
                analytics.consentChanged(action.allowed, AnalyticsSource.SETTINGS)
            }
            SettingsAction.LicensesClicked -> viewModelScope.launch { eventChannel.send(SettingsEvent.OpenLicenses) }
            SettingsAction.SupportClicked -> supportLink.url?.let { url ->
                analytics.supportLinkOpened()
                viewModelScope.launch { eventChannel.send(SettingsEvent.OpenSupportLink(url)) }
            }
            SettingsAction.PrivacyPolicyClicked -> {
                analytics.privacyPolicyOpened()
                viewModelScope.launch { eventChannel.send(SettingsEvent.OpenPrivacyPolicy(PRIVACY_POLICY_URL)) }
            }
            SettingsAction.ChoosePlayerClicked -> viewModelScope.launch { eventChannel.send(SettingsEvent.OpenChoosePlayer) }
            SettingsAction.ChooseClubClicked -> viewModelScope.launch { eventChannel.send(SettingsEvent.OpenChooseClub) }
        }
    }

    private fun UserContext.toUiState(appearance: Appearance) = when (this) {
        UserContext.None -> SettingsUiState(appearance = appearance)
        is UserContext.MyPlayer -> SettingsUiState(
            appearance = appearance,
            myPlayerName = player.name,
            derivedFrom = DerivedFrom.PLAYER,
            derivedClubName = club.name,
            derivedAssociationName = association.code,
        )
        is UserContext.MyClub -> SettingsUiState(
            appearance = appearance,
            myClubName = club.name,
            derivedFrom = DerivedFrom.CLUB,
            derivedClubName = club.name,
            derivedAssociationName = association.code,
        )
    }

    private companion object {
        const val STOP_TIMEOUT_MILLIS = 5_000L
        const val PRIVACY_POLICY_URL = "https://www.stefanirndorfer.at/mobtt/privacy.html"
    }
}
