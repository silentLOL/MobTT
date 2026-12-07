import Foundation
import Shared
import Testing

@testable import MobTT

@MainActor
struct PlayersViewModelTests {
    private let associations = [Association(id: "a1", name: "Wiener Tischtennis-Verband", code: "WTTV"), Association(id: "a2", name: "Kärntner Tischtennisverband", code: "KTTV")]
    private let clubs = [Club(id: "c1", name: "Alpha TTC", associationId: "a1"), Club(id: "c2", name: "Zebra TTC", associationId: "a1")]
    private let lineup = [LineupPlayer(playerId: "p1", name: "Anna Gruber", rcPoints: 1500, ageGroup: nil), LineupPlayer(playerId: "p2", name: "Zoe Zeller", rcPoints: nil, ageGroup: nil)]

    @Test func startsWithNothingChosenAndTheClubRowDisabled() {
        let state = makeViewModel().uiState

        #expect(state.associationName == nil)
        #expect(!state.isClubEnabled)
        #expect(state.list == .noClub)
        #expect(state.sheet == nil)
    }

    @Test func theClubRowDoesNothingWithoutAnAssociation() {
        let viewModel = makeViewModel()

        viewModel.onAction(.clubRowClicked)

        #expect(viewModel.uiState.sheet == nil)
    }

    @Test func theAssociationSheetListsAssociationsAndFiltersThem() async {
        let viewModel = makeViewModel()

        viewModel.onAction(.associationRowClicked)
        await waitUntil { viewModel.uiState.sheet?.content != .loading }
        viewModel.onAction(.sheetQueryChanged("kttv"))

        #expect(viewModel.uiState.sheet?.kind == .association)
        #expect(entryIds(viewModel) == ["a2"])
    }

    @Test func aFailedSheetLoadShowsTheErrorAndRetryRecovers() async {
        var failing = true
        let viewModel = makeViewModel(loadAssociations: { failing ? self.unavailable : self.success(self.associations) })

        viewModel.onAction(.associationRowClicked)
        await waitUntil { viewModel.uiState.sheet?.content != .loading }
        #expect(viewModel.uiState.sheet?.content == .error)

        failing = false
        viewModel.onAction(.sheetRetryClicked)
        await waitUntil { viewModel.uiState.sheet?.content != .loading }

        #expect(entryIds(viewModel) == ["a1", "a2"])
    }

    @Test func noConnectionWhileASheetLoadsShowsTheErrorAndOneSnackbarWithTheSheetRetry() async {
        var failing = true
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(
            loadAssociations: { failing ? self.noConnection : self.success(self.associations) },
            snackbar: snackbar,
            analytics: analytics
        )

        viewModel.onAction(.associationRowClicked)
        await waitUntil { viewModel.uiState.sheet?.content != .loading }

        #expect(viewModel.uiState.sheet?.content == .error)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" } == [LoggedEvent("no_connection_shown", ["screen": "players"])])

        failing = false
        snackbar.performAction()
        await waitUntil { viewModel.uiState.sheet?.content != .loading }

        #expect(entryIds(viewModel) == ["a1", "a2"])
    }

    @Test func choosingAnAssociationClosesTheSheetAndEnablesTheClubRow() async {
        let viewModel = await chooseAssociation(makeViewModel())

        #expect(viewModel.uiState.associationName == "WTTV")
        #expect(viewModel.uiState.isClubEnabled)
        #expect(viewModel.uiState.sheet == nil)
    }

    @Test func theClubSheetListsOnlyTheChosenAssociationsClubs() async {
        var asked: [String] = []
        let viewModel = await chooseAssociation(makeViewModel(loadClubs: { asked.append($0); return self.success(self.clubs) }))

        viewModel.onAction(.clubRowClicked)
        await waitUntil { viewModel.uiState.sheet?.content != .loading }

        #expect(asked == ["a1"])
        #expect(entryIds(viewModel) == ["c1", "c2"])
    }

    @Test func choosingAClubLoadsItsPlayersAndTypingFiltersThem() async {
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel()))
        await waitUntil { viewModel.uiState.list != .loading }
        #expect(playerIds(viewModel) == ["p1", "p2"])

        viewModel.onAction(.queryChanged("zel"))

        #expect(playerIds(viewModel) == ["p2"])
        #expect(viewModel.uiState.clubName == "Alpha TTC")
    }

    @Test func unavailablePlayersShowTheErrorAndRetryReloads() async {
        var failing = true
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(loadPlayers: { _ in failing ? self.unavailable : self.listed(self.lineup) })))
        await waitUntil { viewModel.uiState.list != .loading }
        #expect(viewModel.uiState.list == .error)

        failing = false
        viewModel.onAction(.retryClicked)
        await waitUntil { viewModel.uiState.list != .loading }

        #expect(playerIds(viewModel) == ["p1", "p2"])
    }

    @Test func noConnectionShowsTheErrorAndOneSnackbarAndEvent() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(loadPlayers: { _ in self.noConnection }, snackbar: snackbar, analytics: analytics)))
        await waitUntil { viewModel.uiState.list != .loading }

        #expect(viewModel.uiState.list == .error)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" } == [LoggedEvent("no_connection_shown", ["screen": "players"])])
    }

    @Test func aFailureThatIsNotNoConnectionShowsNoSnackbar() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(loadPlayers: { _ in self.unavailable }, snackbar: snackbar, analytics: analytics)))
        await waitUntil { viewModel.uiState.list != .loading }

        #expect(viewModel.uiState.list == .error)
        #expect(snackbar.messages.isEmpty)
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.isEmpty)
    }

    @Test func theSnackbarRetryReloadsThePlayers() async {
        var failing = true
        let snackbar = SnackbarController()
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(
            loadPlayers: { _ in failing ? self.noConnection : self.listed(self.lineup) },
            snackbar: snackbar
        )))
        await waitUntil { viewModel.uiState.list != .loading }

        failing = false
        snackbar.performAction()
        await waitUntil { viewModel.uiState.list != .loading }

        #expect(playerIds(viewModel) == ["p1", "p2"])
    }

    @Test func aRetryThatFailsAgainWhileTheSnackbarIsUpAddsNoSecondOne() async {
        let snackbar = SnackbarController()
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(loadPlayers: { _ in self.noConnection }, snackbar: snackbar, analytics: analytics)))
        await waitUntil { viewModel.uiState.list != .loading }

        viewModel.onAction(.retryClicked)
        await waitUntil { viewModel.uiState.list != .loading }

        #expect(snackbar.messages.count == 1)
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
    }

    @Test func aClubWithoutTeamsShowsTheNoTeamsStateNotAnEmptyList() async {
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(loadPlayers: { _ in self.noTeams })))
        await waitUntil { viewModel.uiState.list != .loading }

        #expect(viewModel.uiState.list == .noTeams)
    }

    @Test func aClubWithTeamsButNoPlayersStillShowsAnEmptyPlayerList() async {
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(loadPlayers: { _ in self.listed([]) })))
        await waitUntil { viewModel.uiState.list != .loading }

        #expect(viewModel.uiState.list == .players([]))
    }

    @Test func changingTheAssociationClearsTheClubAndTheSearch() async {
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel()))
        await waitUntil { viewModel.uiState.list != .loading }
        viewModel.onAction(.queryChanged("zel"))

        viewModel.onAction(.associationRowClicked)
        viewModel.onAction(.sheetEntryClicked(id: "a2"))

        let state = viewModel.uiState
        #expect(state.associationName == "KTTV")
        #expect(state.clubName == nil)
        #expect(state.query == "")
        #expect(state.list == .noClub)
    }

    @Test func changingTheClubClearsTheSearch() async {
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel()))
        await waitUntil { viewModel.uiState.list != .loading }
        viewModel.onAction(.queryChanged("zel"))

        viewModel.onAction(.clubRowClicked)
        viewModel.onAction(.sheetEntryClicked(id: "c2"))

        #expect(viewModel.uiState.clubName == "Zebra TTC")
        #expect(viewModel.uiState.query == "")
    }

    @Test func tappingAPlayerRemembersThemWithTheirClubAndOpensThem() async {
        var remembered: [Player] = []
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(rememberPlayer: { remembered.append($0) })))
        await waitUntil { viewModel.uiState.list != .loading }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.playerClicked(playerId: "p1", name: "Anna Gruber"))
        let event = await iterator.next()

        #expect(remembered.map { "\($0.id)/\($0.name)/\($0.clubId)" } == ["p1/Anna Gruber/c1"])
        guard case .openPlayer(let playerId)? = event else {
            Issue.record("expected openPlayer")
            return
        }
        #expect(playerId == "p1")
    }

    @Test func inMyPlayerModeTappingAPlayerSavesThemAsMyPlayerAndFinishes() async {
        var saved: [String] = []
        var remembered: [String] = []
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(
            mode: .myPlayer,
            rememberPlayer: { remembered.append($0.id) },
            setMyPlayer: { saved.append($0) }
        )))
        await waitUntil { viewModel.uiState.list != .loading }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.playerClicked(playerId: "p2", name: "Zoe Zeller"))
        let event = await iterator.next()

        #expect(remembered == ["p2"])
        #expect(saved == ["p2"])
        #expect(event == .done)
    }

    @Test func inFavoriteModeTappingAPlayerAddsThemAsAFavoriteAndFinishesWithoutChangingMyPlayer() async {
        var added: [String] = []
        var saved: [String] = []
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(
            mode: .favorite,
            setMyPlayer: { saved.append($0) },
            addFavorite: { favorite in added.append((favorite as? FavoritePlayer)?.id ?? "") }
        )))
        await waitUntil { viewModel.uiState.list != .loading }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.playerClicked(playerId: "p2", name: "Zoe Zeller"))
        let event = await iterator.next()

        #expect(added == ["p2"])
        #expect(saved.isEmpty)
        #expect(event == .done)
    }

    @Test func inFavoriteModeTappingAnExistingFavoriteOnlyFinishes() async {
        var added: [String] = []
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(
            mode: .favorite,
            isFavoritePlayer: { _ in true },
            addFavorite: { favorite in added.append((favorite as? FavoritePlayer)?.id ?? "") }
        )))
        await waitUntil { viewModel.uiState.list != .loading }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.playerClicked(playerId: "p2", name: "Zoe Zeller"))
        let event = await iterator.next()

        #expect(added.isEmpty)
        #expect(event == .done)
    }

    @Test func inMyClubModeTheFlowEndsAtTheClubWithoutLoadingPlayers() async {
        var saved: [String] = []
        var playersLoaded = false
        let viewModel = await chooseAssociation(makeViewModel(
            mode: .myClub,
            loadPlayers: { _ in playersLoaded = true; return self.listed(self.lineup) },
            setMyClub: { saved.append($0) }
        ))
        var iterator = viewModel.events.makeAsyncIterator()

        let finished = await chooseClub(viewModel)
        let event = await iterator.next()

        #expect(!finished.uiState.showsPlayers)
        #expect(finished.uiState.clubName == "Alpha TTC")
        #expect(saved == ["c1"])
        #expect(event == .done)
        #expect(!playersLoaded)
    }

    @Test func inPickClubModeTheClubIsHandedBackAndNothingIsSaved() async {
        var saved: [String] = []
        let viewModel = await chooseAssociation(makeViewModel(mode: .pickClub, setMyClub: { saved.append($0) }))
        var iterator = viewModel.events.makeAsyncIterator()

        _ = await chooseClub(viewModel)
        let event = await iterator.next()

        #expect(event == .clubChosen(clubId: "c1"))
        #expect(saved.isEmpty)
    }

    private func chooseAssociation(_ viewModel: PlayersViewModel) async -> PlayersViewModel {
        viewModel.onAction(.associationRowClicked)
        await waitUntil { viewModel.uiState.sheet?.content != .loading }
        viewModel.onAction(.sheetEntryClicked(id: "a1"))
        return viewModel
    }

    private func chooseClub(_ viewModel: PlayersViewModel) async -> PlayersViewModel {
        viewModel.onAction(.clubRowClicked)
        await waitUntil { viewModel.uiState.sheet?.content != .loading }
        viewModel.onAction(.sheetEntryClicked(id: "c1"))
        return viewModel
    }

    private func entryIds(_ viewModel: PlayersViewModel) -> [String] {
        guard case .entries(let entries)? = viewModel.uiState.sheet?.content else { return [] }
        return entries.map(\.id)
    }

    private func playerIds(_ viewModel: PlayersViewModel) -> [String] {
        guard case .players(let players) = viewModel.uiState.list else { return [] }
        return players.map(\.id)
    }

    @Test func browsingReportsTheScreenAndThePlayerOpened() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(analytics: analytics)))
        await waitUntil { viewModel.uiState.list != .loading }

        viewModel.screenShown()
        viewModel.onAction(.playerClicked(playerId: "p1", name: "Anna Gruber"))
        await waitUntil { analytics.events.count == 2 }

        #expect(analytics.events == [
            LoggedEvent("screen_view", ["firebase_screen": "players", "firebase_screen_class": "players"]),
            LoggedEvent("detail_opened", ["kind": "player", "id": "p1", "from": "players"]),
        ])
    }

    @Test func choosingMyPlayerReportsTheChoiceFromHome() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(mode: .myPlayer, analytics: analytics)))
        await waitUntil { viewModel.uiState.list != .loading }

        viewModel.screenShown()
        viewModel.onAction(.playerClicked(playerId: "p2", name: "Zoe Zeller"))
        await waitUntil { analytics.events.count == 2 }

        #expect(analytics.events == [
            LoggedEvent("screen_view", ["firebase_screen": "choose_player", "firebase_screen_class": "choose_player"]),
            LoggedEvent("my_player_selected", ["source": "home"]),
        ])
    }

    @Test func choosingMyPlayerFromSettingsReportsTheChoiceFromSettings() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(mode: .myPlayer, source: AnalyticsSource.settings, analytics: analytics)))
        await waitUntil { viewModel.uiState.list != .loading }

        viewModel.onAction(.playerClicked(playerId: "p2", name: "Zoe Zeller"))
        await waitUntil { !analytics.events.isEmpty }

        #expect(analytics.events == [LoggedEvent("my_player_selected", ["source": "settings"])])
    }

    // MARK: Refresh

    private let freshLineup = [LineupPlayer(playerId: "p4", name: "Berta Aigner", rcPoints: nil, ageGroup: nil), LineupPlayer(playerId: "p1", name: "Anna Gruber", rcPoints: 1500, ageGroup: nil)]

    private func pulls(_ analytics: RecordingAnalyticsTracker) -> [LoggedEvent] {
        analytics.events.filter { $0.name == "pull_to_refresh" }
    }

    private func loadedViewModel(
        loadPlayers: ((String) async throws -> DataResult)? = nil,
        refreshPlayers: ((String) async throws -> DataResult)? = nil,
        snackbar: SnackbarController? = nil,
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker()
    ) async -> PlayersViewModel {
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(
            loadPlayers: loadPlayers,
            refreshPlayers: refreshPlayers,
            snackbar: snackbar,
            analytics: analytics
        )))
        await waitUntil { viewModel.uiState.list != .loading }
        return viewModel
    }

    @Test func aPullKeepsTheListRaisesThenClearsTheRefreshingFlagAndReportsSuccess() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = await loadedViewModel(refreshPlayers: { _ in
            for await _ in gate { break }
            return self.listed(self.freshLineup)
        }, snackbar: snackbar, analytics: analytics)
        let before = viewModel.uiState.list

        let pull = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }

        #expect(viewModel.uiState.isRefreshing)
        #expect(viewModel.uiState.list == before)
        open.yield()
        await pull.value

        #expect(!viewModel.uiState.isRefreshing)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "players", "result": "success"])])
        #expect(snackbar.messages.isEmpty)
    }

    @Test func aPullReplacesTheOldPlayersWithTheFreshOnesAndKeepsTheTypedName() async {
        let viewModel = await loadedViewModel(refreshPlayers: { _ in self.listed(self.freshLineup) })
        viewModel.onAction(.queryChanged("a"))
        #expect(playerIds(viewModel) == ["p1"])

        await viewModel.refresh()

        #expect(viewModel.uiState.query == "a")
        #expect(playerIds(viewModel) == ["p4", "p1"])
    }

    @Test func aPullAsksForTheChosenClub() async {
        var refreshed: [String] = []
        let viewModel = await loadedViewModel(refreshPlayers: { id in
            refreshed.append(id)
            return self.listed(self.freshLineup)
        })

        await viewModel.refresh()

        #expect(refreshed == ["c1"])
    }

    @Test func aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheList() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let viewModel = await loadedViewModel(refreshPlayers: { _ in self.noConnection }, snackbar: snackbar, analytics: analytics)
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.noConnection(onRetry: {})])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.count == 1)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "players", "result": "failure"])])
    }

    @Test func aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheList() async {
        let analytics = RecordingAnalyticsTracker()
        let snackbar = SnackbarController()
        let viewModel = await loadedViewModel(refreshPlayers: { _ in self.unavailable }, snackbar: snackbar, analytics: analytics)
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(snackbar.messages == [.refreshFailed()])
        #expect(analytics.events.filter { $0.name == "no_connection_shown" }.isEmpty)
        #expect(pulls(analytics) == [LoggedEvent("pull_to_refresh", ["screen": "players", "result": "failure"])])
    }

    @Test func aFailedPullCanBePulledAgainAtOnce() async {
        var attempts = 0
        let viewModel = await loadedViewModel(refreshPlayers: { _ in
            attempts += 1
            return attempts == 1 ? self.noConnection : self.listed(self.freshLineup)
        })
        await viewModel.refresh()

        await viewModel.refresh()

        #expect(playerIds(viewModel) == ["p4", "p1"])
        #expect(!viewModel.uiState.isRefreshing)
    }

    @Test func theOfflineSnackbarOfAPullPullsAgain() async {
        let snackbar = SnackbarController()
        var attempts = 0
        let viewModel = await loadedViewModel(refreshPlayers: { _ in
            attempts += 1
            return attempts == 1 ? self.noConnection : self.listed(self.freshLineup)
        }, snackbar: snackbar)
        await viewModel.refresh()

        snackbar.performAction()
        await waitUntil { playerIds(viewModel) == ["p4", "p1"] }

        #expect(playerIds(viewModel) == ["p4", "p1"])
    }

    @Test func aPullWhileNoClubIsChosenDoesNothing() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(refreshPlayers: { _ in refreshes += 1; return self.listed(self.freshLineup) }, analytics: analytics)

        await viewModel.refresh()

        #expect(refreshes == 0)
        #expect(pulls(analytics).isEmpty)
    }

    @Test func aPullWhileLoadingDoesNothing() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let (gate, _) = AsyncStream<Void>.makeStream()
        let viewModel = await chooseClub(await chooseAssociation(makeViewModel(
            loadPlayers: { _ in
                for await _ in gate { break }
                return self.listed(self.lineup)
            },
            refreshPlayers: { _ in refreshes += 1; return self.listed(self.freshLineup) },
            analytics: analytics
        )))
        for _ in 0..<20 { await Task.yield() }
        #expect(viewModel.uiState.list == .loading)

        await viewModel.refresh()

        #expect(refreshes == 0)
        #expect(pulls(analytics).isEmpty)
    }

    @Test func aPullOnTheErrorStateDoesNothing() async {
        var refreshes = 0
        let snackbar = SnackbarController()
        let viewModel = await loadedViewModel(
            loadPlayers: { _ in self.unavailable },
            refreshPlayers: { _ in refreshes += 1; return self.listed(self.freshLineup) },
            snackbar: snackbar
        )
        #expect(viewModel.uiState.list == .error)

        await viewModel.refresh()

        #expect(viewModel.uiState.list == .error)
        #expect(refreshes == 0)
        #expect(snackbar.messages.isEmpty)
    }

    @Test func aPullOnAClubWithoutTeamsDoesNothing() async {
        var refreshes = 0
        let viewModel = await loadedViewModel(
            loadPlayers: { _ in self.noTeams },
            refreshPlayers: { _ in refreshes += 1; return self.listed(self.freshLineup) }
        )

        await viewModel.refresh()

        #expect(viewModel.uiState.list == .noTeams)
        #expect(refreshes == 0)
    }

    @Test func aSecondPullWhileOneRunsIsIgnored() async {
        var refreshes = 0
        let analytics = RecordingAnalyticsTracker()
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = await loadedViewModel(refreshPlayers: { _ in
            refreshes += 1
            for await _ in gate { break }
            return self.listed(self.freshLineup)
        }, analytics: analytics)

        let first = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }
        await viewModel.refresh()
        open.yield()
        await first.value

        #expect(refreshes == 1)
        #expect(pulls(analytics).count == 1)
    }

    @Test func aPullThatFinishesAfterAnotherClubWasChosenDoesNotReplaceItsList() async {
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = await loadedViewModel(refreshPlayers: { _ in
            for await _ in gate { break }
            return self.listed(self.freshLineup)
        })
        let pull = Task { await viewModel.refresh() }
        for _ in 0..<50 { await Task.yield() }

        viewModel.onAction(.clubRowClicked)
        viewModel.onAction(.sheetEntryClicked(id: "c2"))
        await waitUntil { viewModel.uiState.list != .loading }
        open.yield()
        await pull.value

        #expect(viewModel.uiState.clubName == "Zebra TTC")
        #expect(playerIds(viewModel) == ["p1", "p2"])
    }

    private func makeViewModel(
        mode: PlayersMode = .browse,
        source: String = AnalyticsSource.home,
        loadAssociations: (() async throws -> DataResult)? = nil,
        loadClubs: ((String) async throws -> DataResult)? = nil,
        loadPlayers: ((String) async throws -> DataResult)? = nil,
        refreshPlayers: ((String) async throws -> DataResult)? = nil,
        rememberPlayer: @escaping (Player) async throws -> Void = { _ in },
        setMyPlayer: @escaping (String) async throws -> Void = { _ in },
        isFavoritePlayer: @escaping (String) async -> Bool = { _ in false },
        addFavorite: @escaping (Favorite) async throws -> Void = { _ in },
        setMyClub: @escaping (String) async throws -> Void = { _ in },
        snackbar: SnackbarController? = nil,
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker()
    ) -> PlayersViewModel {
        PlayersViewModel(
            mode: mode,
            source: source,
            loadAssociations: loadAssociations ?? { self.success(self.associations) },
            loadClubs: loadClubs ?? { _ in self.success(self.clubs) },
            loadPlayers: loadPlayers ?? { _ in self.listed(self.lineup) },
            refreshPlayers: refreshPlayers ?? { _ in self.unavailable },
            rememberPlayer: rememberPlayer,
            setMyPlayer: setMyPlayer,
            isFavoritePlayer: isFavoritePlayer,
            addFavorite: addFavorite,
            setMyClub: setMyClub,
            snackbar: snackbar ?? SnackbarController(),
            analytics: analytics
        )
    }

    private func listed(_ players: [LineupPlayer]) -> DataResult { DataResultSuccess(value: ClubPlayersListed(players: players)) }
    private var noTeams: DataResult { DataResultSuccess(value: ClubPlayersNoTeams.shared) }
    private func success(_ value: [Any]) -> DataResult { DataResultSuccess(value: value as NSArray) }
    private var unavailable: DataResult { DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil)) }
    private var noConnection: DataResult { DataResultNoConnection(error: NoConnection(message: "offline", cause: nil)) }
}
