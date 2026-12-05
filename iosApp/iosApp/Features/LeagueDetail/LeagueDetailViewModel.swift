import Foundation
import Observation
import Shared

@MainActor
@Observable
final class LeagueDetailViewModel {
    private(set) var uiState: LeagueDetailUiState = .loading

    private let leagueId: String
    private let highlightTeamId: String?
    private let openedFromTeamId: String?
    private var onlyTeamFixtures = false
    private var chosenFixtureList: LeagueFixtureList?
    private var loadTask: Task<Void, Never>?
    private var fixturesTask: Task<Void, Never>?
    private var rankingTask: Task<Void, Never>?
    private var contextTask: Task<Void, Never>?
    private var fixtures = SectionUiState<[FixtureRowUi]>.loading
    private var selectedTab = LeagueDetailTab.fixtures
    private var ranking = SectionUiState<[PlayerRankingRowUi]>.loading
    private var myPlayerId: String?
    @ObservationIgnored private let eventStream = EventChannel<LeagueDetailEvent>()

    var events: AsyncStream<LeagueDetailEvent> { eventStream.stream }

    private let loadDetail: (String) async throws -> DataResult
    private let loadFixtures: (String) async throws -> DataResult
    private let loadRanking: (String) async throws -> DataResult
    private let refreshDetail: (String) async throws -> DataResult
    private let refreshFixtures: (String) async throws -> DataResult
    private let refreshRanking: (String) async throws -> DataResult
    @ObservationIgnored private let refresher: PullToRefreshRunner
    @ObservationIgnored private let observeUserContext: any AsyncSequence<DataResult, Never>
    @ObservationIgnored private let rememberPlayer: (Player) async throws -> Void
    /// The Players of the loaded ranking, by ID, so a tapped one can be saved before their screen opens.
    @ObservationIgnored private var rankedPlayers: [String: Player] = [:]
    @ObservationIgnored private let snackbar: SnackbarController
    @ObservationIgnored private let leagueTableShareEnabled: Bool
    @ObservationIgnored private let linkTo: (String) -> String?
    @ObservationIgnored private let now: () -> Date
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screenViews: ScreenViewReporter
    private let reportsScreenView: Bool

    init(
        leagueId: String,
        highlightTeamId: String? = nil,
        openedFromTeamId: String? = nil,
        loadDetail: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.loadLeagueDetail(leagueId: $0) },
        loadFixtures: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.loadLeagueFixtures(leagueId: $0) },
        loadRanking: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.loadPlayerRanking(leagueId: $0) },
        refreshDetail: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.refreshLeagueDetail(leagueId: $0) },
        refreshFixtures: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.refreshLeagueFixtures(leagueId: $0) },
        refreshRanking: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.refreshPlayerRanking(leagueId: $0) },
        observeUserContext: any AsyncSequence<DataResult, Never> = KoinHelper.shared.observeUserContext(),
        rememberPlayer: @escaping (Player) async throws -> Void = { try await KoinHelper.shared.getRememberPlayerUseCase().invoke(player: $0) },
        snackbar: SnackbarController = .shared,
        leagueTableShareEnabled: Bool = KoinHelper.shared.isLeagueTableShareEnabled(),
        linkTo: @escaping (String) -> String? = { KoinHelper.shared.leagueLink(leagueId: $0) },
        now: @escaping () -> Date = Date.init,
        analytics: any AnalyticsTracker = AppAnalytics.tracker,
        reportsScreenView: Bool = true
    ) {
        self.reportsScreenView = reportsScreenView
        self.leagueId = leagueId
        self.highlightTeamId = highlightTeamId
        self.openedFromTeamId = openedFromTeamId
        self.loadDetail = loadDetail
        self.loadFixtures = loadFixtures
        self.loadRanking = loadRanking
        self.refreshDetail = refreshDetail
        self.refreshFixtures = refreshFixtures
        self.refreshRanking = refreshRanking
        self.refresher = PullToRefreshRunner(screen: AnalyticsScreen.leagueDetail, analytics: analytics, snackbar: snackbar)
        self.observeUserContext = observeUserContext
        self.rememberPlayer = rememberPlayer
        self.snackbar = snackbar
        self.leagueTableShareEnabled = leagueTableShareEnabled
        self.linkTo = linkTo
        self.now = now
        self.analytics = analytics
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: AnalyticsScreen.leagueDetail)
    }

    /// Reports the screen view, once per screen; inside the League tab the tab reports it instead.
    func screenShown() {
        guard reportsScreenView else { return }
        screenViews.report()
    }

    /// Starts the first load once. It runs outside the view's task, so leaving and returning to the screen neither reloads nor strands it on `.loading`.
    func loadIfNeeded() {
        guard loadTask == nil else { return }
        loadTask = Task { await load() }
        startFixtures()
        contextTask = Task { await observeMyPlayer() }
    }

    func onAction(_ action: LeagueDetailAction) {
        switch action {
        case .retryClicked:
            loadTask?.cancel()
            loadTask = Task { await load() }
            // Only the tabs already opened load again; the others still wait for their first selection.
            if fixturesTask != nil {
                startFixtures()
            }
            if rankingTask != nil {
                startRanking()
            }
        case .tabSelected(let tab):
            selectTab(tab)
        case .shareClicked:
            shareTable()
        case .teamClicked(let teamId):
            analytics.detailOpened(kind: AnalyticsKind.team, id: teamId, from: AnalyticsScreen.leagueDetail)
            eventStream.yield(.openTeam(teamId: teamId))
        case .fixtureInfoClicked(let fixtureId):
            analytics.detailOpened(kind: AnalyticsKind.fixture, id: fixtureId, from: AnalyticsScreen.leagueDetail)
            eventStream.yield(.openFixture(fixtureId: fixtureId))
        case .playerClicked(let playerId):
            analytics.detailOpened(kind: AnalyticsKind.player, id: playerId, from: AnalyticsScreen.leagueDetail)
            openPlayer(playerId)
        case .fixtureListSelected(let list):
            chosenFixtureList = list
            applySections()
        case .onlyTeamFixturesToggled(let enabled):
            onlyTeamFixtures = enabled
            guard case .content(var detail) = uiState else { return }
            detail.onlyTeamFixtures = enabled
            uiState = .content(detail)
        }
    }

    /// A Refresh of the standings and of the pages already opened, bypassing the cache. Pages never opened stay unloaded,
    /// and a failed read keeps everything as it was. Loading and the error state ignore a pull, and so does a Refresh
    /// that is already running. Returns when the Refresh is over, so the native spinner ends then.
    func refresh() async {
        guard case .content = uiState else { return }
        await refresher.run(
            onRetry: { [weak self] in Task { await self?.refresh() } },
            setRefreshing: { [weak self] refreshing in self?.setRefreshing(refreshing) },
            work: { [weak self] in await self?.readFreshData() ?? .failed }
        )
    }

    private func setRefreshing(_ refreshing: Bool) {
        guard case .content(var detail) = uiState else { return }
        detail.isRefreshing = refreshing
        uiState = .content(detail)
    }

    private func readFreshData() async -> RefreshOutcome {
        let leagueId = leagueId
        let refreshFixtures: ((String) async throws -> DataResult)?
        if case .loaded = fixtures { refreshFixtures = self.refreshFixtures } else { refreshFixtures = nil }
        let refreshRanking: ((String) async throws -> DataResult)?
        if case .loaded = ranking { refreshRanking = self.refreshRanking } else { refreshRanking = nil }
        let refreshDetail = refreshDetail
        async let detailRead = FreshRead(refreshDetail, leagueId)
        async let fixturesRead = FreshRead(refreshFixtures, leagueId)
        async let rankingRead = FreshRead(refreshRanking, leagueId)
        let (detail, fixtures, ranking) = await (detailRead, fixturesRead, rankingRead)
        let outcome = [detail, fixtures, ranking].compactMap(\.failure).combined
        guard outcome == .refreshed else { return outcome }
        guard let freshDetail = detail.result else { return .failed }
        apply(detail: freshDetail, fixtures: fixtures.result, ranking: ranking.result)
        return .refreshed
    }

    private func apply(detail: DataResult, fixtures freshFixtures: DataResult?, ranking freshRanking: DataResult?) {
        if let loaded = freshFixtures, case .success(let success) = onEnum(of: loaded), let value = success.value as? [Fixture] {
            let highlightTeamId = highlightTeamId
            fixtures = .loaded(value.map { $0.toUi(highlightTeamId: highlightTeamId) })
        }
        if let loaded = freshRanking, case .success(let success) = onEnum(of: loaded), let value = success.value as? [PlayerRankingRow] {
            rankedPlayers = Dictionary(value.map { ($0.ranked.player.id, $0.ranked.player) }, uniquingKeysWith: { first, _ in first })
            ranking = .loaded(value.map { $0.toUi() })
        }
        guard case .content(let current) = uiState else { return }
        var next = current
        if case .success(let success) = onEnum(of: detail), let value = success.value as? LeagueDetail {
            next = withSections(value.toUi(highlightTeamId: highlightTeamId, openedFromTeamId: openedFromTeamId, onlyTeamFixtures: onlyTeamFixtures))
        } else {
            next = withSections(current)
        }
        next.isRefreshing = current.isRefreshing
        uiState = .content(next)
    }

    private func shareTable() {
        guard case .content(let detail) = uiState, detail.canShare else { return }
        analytics.leagueTableShareTapped()
        eventStream.yield(.shareLeagueTable(LeagueTableShare(
            leagueName: detail.leagueName,
            standings: detail.standings,
            highlightIsMyTeam: detail.highlightIsMyTeam,
            drawnOn: now(),
            link: linkTo(leagueId)
        )))
    }

    private func selectTab(_ tab: LeagueDetailTab) {
        guard tab != selectedTab else { return }
        selectedTab = tab
        analytics.leagueDetailTabSelected(tab: tab.analyticsValue)
        switch tab {
        case .standings: break
        case .fixtures: if fixturesTask == nil { startFixtures() }
        case .ranking: if rankingTask == nil { startRanking() }
        }
        applySections()
    }

    private func load() async {
        uiState = .loading
        do {
            let result = try await loadDetail(leagueId)
            guard !Task.isCancelled else { return }
            switch onEnum(of: result) {
            case .success(let success): uiState = (success.value as? LeagueDetail).map { .content(withSections($0.toUi(highlightTeamId: highlightTeamId, openedFromTeamId: openedFromTeamId, onlyTeamFixtures: onlyTeamFixtures))) } ?? .error
            case .unavailable: uiState = .error
            case .noConnection:
                uiState = .error
                reportNoConnection()
            }
        } catch {
            // Only cancellation can throw now, and the load that replaced this one owns the state.
        }
    }

    /// The League and its pages that failed together produce one snackbar (the controller drops a repeat). Its Retry reloads the League and only the pages already opened, as the inline retry does.
    private func reportNoConnection() {
        if snackbar.show(.noConnection(onRetry: { [weak self] in self?.onAction(.retryClicked) })) {
            analytics.noConnectionShown(screen: AnalyticsScreen.leagueDetail)
        }
    }

    private func startFixtures() {
        fixturesTask?.cancel()
        fixturesTask = Task {
            fixtures = .loading
            applySections()
            let highlightTeamId = highlightTeamId
            guard let loaded = await loadSection({ try await self.loadFixtures(self.leagueId) }, map: { (value: [Fixture]) in
                value.map { $0.toUi(highlightTeamId: highlightTeamId) }
            }) else { return }
            fixtures = loaded
            applySections()
        }
    }

    /// XTTV cannot look a Player up by ID, so the ranked Player is saved before their screen opens, as the Team and Club screens do; otherwise the Player screen would find nothing.
    private func openPlayer(_ playerId: String) {
        let player = rankedPlayers[playerId]
        Task {
            if let player {
                try? await rememberPlayer(player)
            }
            eventStream.yield(.openPlayer(playerId: playerId))
        }
    }

    private func startRanking() {
        rankingTask?.cancel()
        rankingTask = Task {
            ranking = .loading
            applySections()
            guard let loaded = await loadSection({ try await self.loadRanking(self.leagueId) }, map: { (value: [PlayerRankingRow]) in
                rankedPlayers = Dictionary(value.map { ($0.ranked.player.id, $0.ranked.player) }, uniquingKeysWith: { first, _ in first })
                return value.map { $0.toUi() }
            }) else { return }
            ranking = loaded
            applySections()
        }
    }

    /// Nil when the load was cancelled, so the load that replaced it owns the section.
    private func loadSection<Item, Value: Equatable>(
        _ load: () async throws -> DataResult,
        map: ([Item]) -> Value
    ) async -> SectionUiState<Value>? {
        do {
            let result = try await load()
            guard !Task.isCancelled else { return nil }
            switch onEnum(of: result) {
            case .success(let success): return (success.value as? [Item]).map { .loaded(map($0)) } ?? .unavailable
            case .unavailable: return .unavailable
            case .noConnection:
                reportNoConnection()
                return .unavailable
            }
        } catch {
            // Only cancellation can throw now.
            return nil
        }
    }

    private func observeMyPlayer() async {
        for await result in observeUserContext {
            guard case .success(let success) = onEnum(of: result) else { continue }
            myPlayerId = (success.value as? UserContextMyPlayer)?.player.id
            applySections()
        }
    }

    private func withSections(_ detail: LeagueDetailUi) -> LeagueDetailUi {
        var detail = detail
        detail.fixtures = fixtures
        detail.chosenFixtureList = chosenFixtureList
        detail.selectedTab = selectedTab
        detail.ranking = ranking
        detail.myPlayerId = myPlayerId
        detail.shareEnabled = leagueTableShareEnabled
        return detail
    }

    private func applySections() {
        guard case .content(let detail) = uiState else { return }
        uiState = .content(withSections(detail))
    }
}

/// One read of a Refresh: skipped for a page never opened, and lost when it threw, which only a cancellation does.
private enum FreshRead {
    case skipped
    case read(DataResult)
    case lost

    init(_ load: ((String) async throws -> DataResult)?, _ leagueId: String) async {
        guard let load else {
            self = .skipped
            return
        }
        do {
            self = .read(try await load(leagueId))
        } catch {
            self = .lost
        }
    }

    var result: DataResult? {
        if case .read(let result) = self { result } else { nil }
    }

    var failure: RefreshOutcome? {
        switch self {
        case .skipped: nil
        case .read(let result): result.refreshFailure
        case .lost: .failed
        }
    }
}

private extension LeagueDetailTab {
    var analyticsValue: String {
        switch self {
        case .standings: AnalyticsTab.standings
        case .fixtures: AnalyticsTab.fixtures
        case .ranking: AnalyticsTab.ranking
        }
    }
}

private extension PlayerRankingRow {
    func toUi() -> PlayerRankingRowUi {
        PlayerRankingRowUi(
            playerId: ranked.player.id,
            teamId: ranked.teamId,
            name: ranked.player.name,
            rank: ranked.rank?.intValue,
            teamName: teamName,
            matchesWon: Int(ranked.matchesWon),
            matchesLost: Int(ranked.matchesLost),
            gamesPlayed: Int(ranked.gamesPlayed)
        )
    }
}

private extension LeagueDetail {
    func toUi(highlightTeamId: String?, openedFromTeamId: String?, onlyTeamFixtures: Bool) -> LeagueDetailUi {
        LeagueDetailUi(
            leagueName: league.name,
            standings: standings.map {
                StandingRowUi(
                    id: $0.teamId,
                    position: Int($0.position),
                    teamName: $0.teamName,
                    played: Int($0.played),
                    points: Int($0.points),
                    isThisTeam: $0.teamId == highlightTeamId,
                    opensTeam: $0.teamId != openedFromTeamId
                )
            },
            canFilterToTeam: highlightTeamId != nil,
            highlightIsMyTeam: highlightTeamId != nil && openedFromTeamId == nil,
            onlyTeamFixtures: onlyTeamFixtures && highlightTeamId != nil
        )
    }
}

private extension Fixture {
    func toUi(highlightTeamId: String?) -> FixtureRowUi {
        let score = (status as? FixtureStatusFinished)?.score
        return FixtureRowUi(
            id: id,
            homeTeamId: homeTeamId,
            homeTeamName: homeTeamName,
            awayTeamId: awayTeamId,
            awayTeamName: awayTeamName,
            startsAt: Date(timeIntervalSince1970: TimeInterval(startsAt.toEpochMilliseconds()) / 1000),
            venue: venue,
            score: score.map { FixtureScoreUi(home: Int($0.homeMatchesWon), away: Int($0.awayMatchesWon)) },
            isThisTeam: highlightTeamId != nil && (homeTeamId == highlightTeamId || awayTeamId == highlightTeamId)
        )
    }
}
