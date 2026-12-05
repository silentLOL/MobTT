import Foundation
import Shared
import Testing

@testable import MobTT

@MainActor
struct SettingsViewModelTests {
    private let association = Association(id: "w", name: "WTTV", code: "WTTV")
    private let club = Club(id: "c1", name: "Nussdorf TTC", associationId: "w")

    @Test func usageConsentToggleShowsTheStoredAnswer() async {
        let viewModel = makeViewModel(emitting: [], consents: [.unanswered, .allowed])

        await viewModel.observe()

        #expect(viewModel.uiState.usageConsentAllowed)
    }

    @Test func declinedAndUnansweredBothShowTheToggleOff() async {
        let viewModel = makeViewModel(emitting: [], consents: [.allowed, .declined])

        await viewModel.observe()

        #expect(!viewModel.uiState.usageConsentAllowed)
    }

    @Test func togglingSavesTheAnswer() async {
        var saved: [Bool] = []
        let viewModel = makeViewModel(emitting: [], setUsageConsent: { saved.append($0) })

        viewModel.onAction(.usageConsentToggled(true))
        await waitUntil { !saved.isEmpty }

        #expect(saved == [true])
    }

    @Test func chosenPlayerShowsItsClubAndAssociation() async {
        let player = Player(id: "p1", name: "Anna Gruber", clubId: "c1")
        let context = UserContextMyPlayer(player: player, club: club, association: association)
        let viewModel = makeViewModel(emitting: [DataResultSuccess(value: context)])

        await viewModel.observe()

        #expect(viewModel.uiState == SettingsUiState(
            myPlayerName: "Anna Gruber",
            derivedFrom: .player,
            derivedClubName: "Nussdorf TTC",
            derivedAssociationName: "WTTV"
        ))
    }

    @Test func chosenClubShowsNoPlayerAndItsAssociation() async {
        let context = UserContextMyClub(club: club, association: association)
        let viewModel = makeViewModel(emitting: [DataResultSuccess(value: context)])

        await viewModel.observe()

        #expect(viewModel.uiState == SettingsUiState(
            myClubName: "Nussdorf TTC",
            derivedFrom: .club,
            derivedClubName: "Nussdorf TTC",
            derivedAssociationName: "WTTV"
        ))
    }

    @Test func nothingChosenShowsTheEmptyState() async {
        let viewModel = makeViewModel(emitting: [DataResultSuccess(value: UserContextNone.shared)])

        await viewModel.observe()

        #expect(viewModel.uiState == SettingsUiState())
    }

    @Test func unavailableDataFallsBackToNothingChosen() async {
        let viewModel = makeViewModel(emitting: [DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil))])

        await viewModel.observe()

        #expect(viewModel.uiState == SettingsUiState())
    }

    @Test func theChooseButtonsAskToOpenTheChooseScreens() async {
        let viewModel = makeViewModel(emitting: [])
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.choosePlayerClicked)
        viewModel.onAction(.chooseClubClicked)

        #expect(await events.next() == .openChoosePlayer)
        #expect(await events.next() == .openChooseClub)
    }

    @Test func theCoffeeRowShowsOnlyWhenATipPageIsSet() {
        #expect(!makeViewModel(emitting: []).uiState.showSupportLink)
        #expect(makeViewModel(emitting: [], supportUrl: "https://example.org/coffee").uiState.showSupportLink)
    }

    @Test func tappingTheCoffeeRowOpensTheTipPageAndLogsIt() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(emitting: [], supportUrl: "https://example.org/coffee", analytics: analytics)
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.supportClicked)

        #expect(await events.next() == .openSupportLink(URL(string: "https://example.org/coffee")!))
        #expect(analytics.events == [LoggedEvent("support_link_opened", [:])])
    }

    @Test func tappingThePrivacyPolicyRowOpensThePolicyAndLogsIt() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(emitting: [], analytics: analytics)
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.privacyPolicyClicked)

        #expect(await events.next() == .openPrivacyPolicy(URL(string: "https://www.stefanirndorfer.at/mobtt/privacy.html")!))
        #expect(analytics.events == [LoggedEvent("privacy_policy_opened", [:])])
    }

    @Test func tappingTheLicensesRowAsksToOpenTheLicenses() async {
        let viewModel = makeViewModel(emitting: [])
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.licensesClicked)

        #expect(await events.next() == .openLicenses)
    }

    @Test func tappingTheCoffeeRowWithoutATipPageDoesNothing() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(emitting: [], analytics: analytics)

        viewModel.onAction(.supportClicked)
        viewModel.onAction(.usageConsentToggled(true))
        await waitUntil { !analytics.events.isEmpty }

        #expect(analytics.events == [LoggedEvent("consent_changed", ["enabled": "true", "source": "settings"])])
    }

    /// SwiftUI cancels a view's `.task` when another screen covers it, and runs it again on return.
    @Test func theCoffeeRowStillOpensTheTipPageAfterTheScreenWasCoveredAndShownAgain() async {
        let viewModel = makeViewModel(emitting: [], supportUrl: "https://example.org/coffee")
        let covered = Task { for await _ in viewModel.events {} }
        covered.cancel()
        await covered.value
        var events = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.supportClicked)

        #expect(await events.next() == .openSupportLink(URL(string: "https://example.org/coffee")!))
    }

    @Test func reportsTheScreenViewAppearanceAndConsentChanges() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(emitting: [], analytics: analytics)

        viewModel.screenShown()
        viewModel.onAction(.appearanceSelected(.dark))
        viewModel.onAction(.usageConsentToggled(true))
        await waitUntil { analytics.events.count == 3 }

        #expect(analytics.events == [
            LoggedEvent("screen_view", ["firebase_screen": "settings", "firebase_screen_class": "settings"]),
            LoggedEvent("setting_changed", ["setting": "appearance", "value": "dark"]),
            LoggedEvent("consent_changed", ["enabled": "true", "source": "settings"]),
        ])
    }

    private func makeViewModel(
        emitting results: [DataResult],
        consents: [UsageConsent] = [],
        setUsageConsent: @escaping (Bool) async throws -> Void = { _ in },
        supportUrl: String? = nil,
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker()
    ) -> SettingsViewModel {
        let stream = AsyncStream<DataResult> { continuation in
            results.forEach { continuation.yield($0) }
            continuation.finish()
        }
        let consentStream = AsyncStream<UsageConsent> { continuation in
            consents.forEach { continuation.yield($0) }
            continuation.finish()
        }
        return SettingsViewModel(
            observeUserContext: stream,
            observeUsageConsent: consentStream,
            setUsageConsent: setUsageConsent,
            supportUrl: supportUrl,
            analytics: analytics
        )
    }
}
