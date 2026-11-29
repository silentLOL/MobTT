import Foundation
import Observation
import Shared

@MainActor
@Observable
final class SettingsViewModel {
    private var state = SettingsUiState()
    private var usageConsentAllowed = false

    @ObservationIgnored private let observeUserContext: any AsyncSequence<DataResult, Never>
    @ObservationIgnored private let observeUsageConsent: any AsyncSequence<UsageConsent, Never>
    @ObservationIgnored private let setUsageConsent: (Bool) async throws -> Void
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screenViews: ScreenViewReporter
    @ObservationIgnored private let supportUrl: URL?
    @ObservationIgnored private var eventContinuation: AsyncStream<SettingsEvent>.Continuation?

    static let privacyPolicyUrl = URL(string: "https://www.stefanirndorfer.at/mobtt/privacy.html")!

    /// A stream per subscriber, the latest one receiving events: SwiftUI cancels a view's `.task` when another screen
    /// covers it, which ends a stream for good, so the view must be able to subscribe again on return.
    var events: AsyncStream<SettingsEvent> {
        AsyncStream { eventContinuation = $0 }
    }

    init(
        observeUserContext: any AsyncSequence<DataResult, Never> = KoinHelper.shared.observeUserContext(),
        observeUsageConsent: any AsyncSequence<UsageConsent, Never> = KoinHelper.shared.getObserveUsageConsentUseCase().invoke(),
        setUsageConsent: @escaping (Bool) async throws -> Void = { try await KoinHelper.shared.getSetUsageConsentUseCase().invoke(allowed: $0) },
        supportUrl: String? = KoinHelper.shared.supportUrl(),
        analytics: any AnalyticsTracker = AppAnalytics.tracker
    ) {
        self.observeUserContext = observeUserContext
        self.observeUsageConsent = observeUsageConsent
        self.setUsageConsent = setUsageConsent
        self.supportUrl = supportUrl.flatMap { URL(string: $0) }
        self.analytics = analytics
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: AnalyticsScreen.settings)
    }

    /// Reports the screen view, once per screen.
    func screenShown() {
        screenViews.report()
    }

    var uiState: SettingsUiState {
        var result = state
        result.usageConsentAllowed = usageConsentAllowed
        result.showSupportLink = supportUrl != nil
        return result
    }

    /// Runs until the calling task is cancelled.
    func observe() async {
        await withTaskGroup(of: Void.self) { group in
            group.addTask { @MainActor in await self.observeContext() }
            group.addTask { @MainActor in await self.observeConsent() }
        }
    }

    private func observeContext() async {
        for await result in observeUserContext {
            switch onEnum(of: result) {
            case .success(let success): apply((success.value as? UserContext) ?? UserContextNone.shared)
            // Home shows the failure; Settings falls back to nothing chosen until a later emission.
            case .unavailable, .noConnection: apply(UserContextNone.shared)
            }
        }
    }

    private func observeConsent() async {
        for await consent in observeUsageConsent {
            usageConsentAllowed = consent == .allowed
        }
    }

    func onAction(_ action: SettingsAction) {
        switch action {
        case .choosePlayerClicked:
            eventContinuation?.yield(.openChoosePlayer)
        case .chooseClubClicked:
            eventContinuation?.yield(.openChooseClub)
        case .appearanceSelected(let choice):
            analytics.settingChanged(setting: AnalyticsSetting.appearance, value: choice.rawValue)
        case .supportClicked:
            guard let supportUrl else { return }
            analytics.supportLinkOpened()
            eventContinuation?.yield(.openSupportLink(supportUrl))
        case .privacyPolicyClicked:
            analytics.privacyPolicyOpened()
            eventContinuation?.yield(.openPrivacyPolicy(Self.privacyPolicyUrl))
        case .licensesClicked:
            eventContinuation?.yield(.openLicenses)
        case .usageConsentToggled(let allowed):
            Task {
                guard (try? await setUsageConsent(allowed)) != nil else { return }
                analytics.consentChanged(enabled: allowed, source: AnalyticsSource.settings)
            }
        }
    }

    private func apply(_ context: UserContext) {
        switch onEnum(of: context) {
        case .none:
            state = SettingsUiState()
        case .myPlayer(let myPlayer):
            state = SettingsUiState(
                myPlayerName: myPlayer.player.name,
                derivedFrom: .player,
                derivedClubName: myPlayer.club.name,
                derivedAssociationName: myPlayer.association.code
            )
        case .myClub(let myClub):
            state = SettingsUiState(
                myClubName: myClub.club.name,
                derivedFrom: .club,
                derivedClubName: myClub.club.name,
                derivedAssociationName: myClub.association.code
            )
        }
    }
}
