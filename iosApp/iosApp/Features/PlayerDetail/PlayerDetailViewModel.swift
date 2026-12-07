import Foundation
import Observation
import Shared

@MainActor
@Observable
final class PlayerDetailViewModel {
    private(set) var uiState: PlayerDetailUiState = .loading

    private let playerId: String
    private var loadTask: Task<Void, Never>?
    @ObservationIgnored private var player: Player?
    @ObservationIgnored private var clubTask: Task<Void, Never>?
    @ObservationIgnored private var teamsTask: Task<Void, Never>?
    @ObservationIgnored private var ratingsCentralId: String?
    @ObservationIgnored private var ratingsCentralIdTask: Task<Void, Never>?
    @ObservationIgnored private var ratingHistoryTask: Task<Void, Never>?
    @ObservationIgnored private var favorites: Set<AnyHashable> = []

    @ObservationIgnored private let eventStream = EventChannel<PlayerDetailEvent>()
    @ObservationIgnored private let loadPlayer: (String) async throws -> DataResult
    @ObservationIgnored private let loadClub: (Player) async throws -> DataResult
    @ObservationIgnored private let loadTeams: (Player) async throws -> DataResult
    @ObservationIgnored private let ratingHistoryEnabled: Bool
    @ObservationIgnored private let ratingHistoryShareEnabled: Bool
    @ObservationIgnored private let linkTo: (String) -> String?
    @ObservationIgnored private let loadRatingsCentralId: (String, [String]) async throws -> DataResult
    @ObservationIgnored private let loadRatingHistory: (String) async throws -> DataResult
    @ObservationIgnored private let refreshClub: (Player) async throws -> DataResult
    @ObservationIgnored private let refreshTeams: (Player) async throws -> DataResult
    @ObservationIgnored private let refreshRatingHistory: (String) async throws -> DataResult
    @ObservationIgnored private let refresher: PullToRefreshRunner
    @ObservationIgnored private let now: () -> Date
    @ObservationIgnored private let ratingExplanationUrl: URL?
    @ObservationIgnored private let observeFavorites: any AsyncSequence<Set<AnyHashable>, Never>
    @ObservationIgnored private let addFavorite: (Favorite) async throws -> Void
    @ObservationIgnored private let removeFavorite: (Favorite) async throws -> Void
    @ObservationIgnored private let reviewVisit: any ReviewVisit
    @ObservationIgnored private var viewCounting: Task<Void, Never>?
    @ObservationIgnored private let snackbar: SnackbarController
    @ObservationIgnored private let analytics: any AnalyticsTracker
    @ObservationIgnored private let screenViews: ScreenViewReporter

    init(
        playerId: String,
        loadPlayer: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.loadPlayer(playerId: $0) },
        loadClub: @escaping (Player) async throws -> DataResult = { try await KoinHelper.shared.loadPlayerClub(player: $0) },
        loadTeams: @escaping (Player) async throws -> DataResult = { try await KoinHelper.shared.loadPlayerTeams(player: $0) },
        ratingHistoryEnabled: Bool = KoinHelper.shared.isRatingHistoryEnabled(),
        ratingHistoryShareEnabled: Bool = KoinHelper.shared.isRatingHistoryShareEnabled(),
        linkTo: @escaping (String) -> String? = { KoinHelper.shared.playerLink(playerId: $0) },
        loadRatingsCentralId: @escaping (String, [String]) async throws -> DataResult = { try await KoinHelper.shared.loadRatingsCentralId(playerId: $0, leagueIds: $1) },
        loadRatingHistory: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.loadRatingHistory(ratingsCentralId: $0) },
        refreshClub: @escaping (Player) async throws -> DataResult = { try await KoinHelper.shared.refreshPlayerClub(player: $0) },
        refreshTeams: @escaping (Player) async throws -> DataResult = { try await KoinHelper.shared.refreshPlayerTeams(player: $0) },
        refreshRatingHistory: @escaping (String) async throws -> DataResult = { try await KoinHelper.shared.refreshRatingHistory(ratingsCentralId: $0) },
        now: @escaping () -> Date = Date.init,
        ratingExplanationUrl: URL? = URL(string: KoinHelper.shared.ratingHistoryExplanationUrl()),
        observeFavorites: any AsyncSequence<Set<AnyHashable>, Never> = KoinHelper.shared.getObserveFavoritesUseCase().invoke(),
        addFavorite: @escaping (Favorite) async throws -> Void = { try await KoinHelper.shared.getAddFavoriteUseCase().invoke(favorite: $0) },
        removeFavorite: @escaping (Favorite) async throws -> Void = { try await KoinHelper.shared.getRemoveFavoriteUseCase().invoke(favorite: $0) },
        reviewVisit: any ReviewVisit = SharedReviewVisit(),
        snackbar: SnackbarController = .shared,
        analytics: any AnalyticsTracker = AppAnalytics.tracker
    ) {
        self.playerId = playerId
        self.loadPlayer = loadPlayer
        self.loadClub = loadClub
        self.loadTeams = loadTeams
        self.ratingHistoryEnabled = ratingHistoryEnabled
        self.ratingHistoryShareEnabled = ratingHistoryShareEnabled
        self.linkTo = linkTo
        self.loadRatingsCentralId = loadRatingsCentralId
        self.loadRatingHistory = loadRatingHistory
        self.refreshClub = refreshClub
        self.refreshTeams = refreshTeams
        self.refreshRatingHistory = refreshRatingHistory
        self.refresher = PullToRefreshRunner(screen: AnalyticsScreen.playerDetail, analytics: analytics, snackbar: snackbar)
        self.now = now
        self.ratingExplanationUrl = ratingExplanationUrl
        self.observeFavorites = observeFavorites
        self.addFavorite = addFavorite
        self.removeFavorite = removeFavorite
        self.reviewVisit = reviewVisit
        self.snackbar = snackbar
        self.analytics = analytics
        self.screenViews = ScreenViewReporter(tracker: analytics, screen: AnalyticsScreen.playerDetail)
    }

    /// The screen was popped (its state is released), which is when the Review prompt's visit ends. Pushing another screen on top does not get here.
    deinit {
        let visit = reviewVisit
        let analytics = analytics
        let counting = viewCounting
        Task {
            await counting?.value
            if await visit.leave() {
                analytics.reviewPromptRequested()
            }
        }
    }

    /// Reports the screen view, once per screen.
    func screenShown() {
        screenViews.report()
    }

    var events: AsyncStream<PlayerDetailEvent> { eventStream.stream }

    /// Follows the Favorites until the calling task is cancelled. The load itself runs from `loadIfNeeded()`.
    func observe() async {
        for await set in observeFavorites {
            favorites = set
            refreshFavorite()
        }
    }

    /// Starts the first load once: the Player, then the Club and the Teams side by side. It runs outside the view's task, so leaving and returning to the screen neither reloads nor strands it on `.loading`.
    func loadIfNeeded() {
        guard loadTask == nil else { return }
        loadTask = Task { await load() }
    }

    func onAction(_ action: PlayerDetailAction) {
        switch action {
        case .favoriteClicked:
            toggleFavorite()
        case .clubClicked:
            guard case .content(let detail) = uiState else { return }
            analytics.detailOpened(kind: AnalyticsKind.club, id: detail.clubId, from: AnalyticsScreen.playerDetail)
            eventStream.yield(.openClub(clubId: detail.clubId))
        case .teamClicked(let id):
            analytics.detailOpened(kind: AnalyticsKind.team, id: id, from: AnalyticsScreen.playerDetail)
            eventStream.yield(.openTeam(teamId: id))
        case .clubRetryClicked:
            startClub()
        case .teamsRetryClicked:
            startTeams()
        case .ratingHistoryRetryClicked:
            startRatingHistory()
        case .ratingHistoryShareClicked:
            shareRatingHistory()
        case .ratingInfoClicked:
            updateContent { $0.ratingInfoShown = true }
            analytics.ratingInfoOpened()
        case .ratingInfoDismissed:
            updateContent { $0.ratingInfoShown = false }
        case .ratingInfoLinkClicked:
            guard let ratingExplanationUrl else { return }
            eventStream.yield(.openWebPage(url: ratingExplanationUrl))
        case .ratingHistorySpanChosen(let span):
            updateContent {
                $0.ratingHistory?.span = span
                $0.ratingHistory?.since = firstDay(of: span)
            }
        }
    }

    /// A Refresh of the Club, the Teams and the Rating history that have loaded, bypassing the cache. Sections still
    /// loading or unavailable are left alone, and a failed read keeps everything as it was. The Player comes from the
    /// picked Players on this device, so it is not read again. Loading and the unavailable state ignore a pull, and so
    /// does a Refresh that is already running. Returns when the Refresh is over, so the native spinner ends then.
    func refresh() async {
        guard case .content = uiState else { return }
        await refresher.run(
            onRetry: { [weak self] in Task { await self?.refresh() } },
            setRefreshing: { [weak self] refreshing in self?.updateContent { $0.isRefreshing = refreshing } },
            work: { [weak self] in await self?.readFreshData() ?? .failed }
        )
    }

    private func readFreshData() async -> RefreshOutcome {
        guard let player, case .content(let detail) = uiState else { return .failed }
        let refreshClub: ((Player) async throws -> DataResult)?
        if case .loaded = detail.club { refreshClub = self.refreshClub } else { refreshClub = nil }
        let refreshTeams: ((Player) async throws -> DataResult)?
        if case .loaded = detail.teams { refreshTeams = self.refreshTeams } else { refreshTeams = nil }
        let refreshHistory: ((String) async throws -> DataResult)?
        let historyId: String
        if let ratingsCentralId, let history = detail.ratingHistory?.history, case .loaded = history {
            refreshHistory = refreshRatingHistory
            historyId = ratingsCentralId
        } else {
            refreshHistory = nil
            historyId = ""
        }
        async let clubRead = FreshRead(refreshClub, player)
        async let teamsRead = FreshRead(refreshTeams, player)
        async let historyRead = FreshRead(refreshHistory, historyId)
        let (club, teams, history) = await (clubRead, teamsRead, historyRead)
        let outcome = [club, teams, history].compactMap(\.failure).combined
        guard outcome == .refreshed else { return outcome }
        apply(club: club.result, teams: teams.result, history: history.result)
        return .refreshed
    }

    private func apply(club: DataResult?, teams: DataResult?, history: DataResult?) {
        updateContent { detail in
            if let club, case .success(let success) = onEnum(of: club) {
                detail.club = .loaded((success.value as? PlayerClub)?.toUi())
            }
            if let teams, case .success(let success) = onEnum(of: teams), let value = success.value as? PlayerTeams {
                detail.teams = .loaded(value.toUi())
            }
            if let history, case .success(let success) = onEnum(of: history), detail.ratingHistory != nil {
                detail.ratingHistory?.history = .loaded((success.value as? RatingHistory)?.toUi() ?? RatingHistoryUi(updates: []))
            }
        }
    }

    private func shareRatingHistory() {
        guard case .content(let detail) = uiState, let section = detail.ratingHistory, section.canShare, let latest = section.visibleUpdates.last else { return }
        analytics.ratingHistoryShareTapped()
        eventStream.yield(.shareRatingHistory(RatingHistoryShare(playerName: detail.playerName, points: latest.points, deviation: latest.deviation, updates: section.visibleUpdates, link: linkTo(playerId))))
    }

    private func refreshFavorite() {
        guard case .content(var detail) = uiState else { return }
        let isFavorite = isFavoritePlayer
        guard detail.isFavorite != isFavorite else { return }
        detail.isFavorite = isFavorite
        uiState = .content(detail)
    }

    private var isFavoritePlayer: Bool {
        favorites.contains { ($0 as? FavoritePlayer)?.id == playerId }
    }

    private func toggleFavorite() {
        guard case .content(let detail) = uiState else { return }
        let favorite = FavoritePlayer(id: playerId)
        Task {
            let saved = detail.isFavorite ? (try? await removeFavorite(favorite)) != nil : (try? await addFavorite(favorite)) != nil
            if saved {
                analytics.favoriteToggled(kind: AnalyticsKind.player, id: playerId, enabled: !detail.isFavorite)
            }
        }
    }

    private func load() async {
        uiState = .loading
        do {
            let result = try await loadPlayer(playerId)
            guard !Task.isCancelled else { return }
            guard case .success(let success) = onEnum(of: result), let player = success.value as? Player else {
                uiState = .unavailable
                return
            }
            self.player = player
            uiState = .content(PlayerDetailUi(playerName: player.name, clubId: player.clubId, isFavorite: isFavoritePlayer))
            startClub()
            startTeams()
        } catch {
            // Only cancellation can throw now, and the load that replaced this one owns the state.
        }
    }

    private func startClub() {
        guard let player else { return }
        clubTask?.cancel()
        clubTask = Task {
            updateContent { $0.club = .loading }
            guard let section = await loadSection({ try await self.loadClub(player) }, map: { (club: PlayerClub?) in club?.toUi() }) else { return }
            updateContent { $0.club = section }
        }
    }

    private func startTeams() {
        guard let player else { return }
        teamsTask?.cancel()
        teamsTask = Task {
            updateContent { $0.teams = .loading }
            let result = try? await loadTeams(player)
            guard !Task.isCancelled else { return }
            guard let result, case .success(let success) = onEnum(of: result), let teams = success.value as? PlayerTeams else {
                if let result, case .noConnection = onEnum(of: result) {
                    reportNoConnection()
                }
                updateContent { $0.teams = .unavailable }
                return
            }
            updateContent { $0.teams = .loaded(teams.toUi()) }
            findRatingsCentralId(player: player, leagueIds: teams.teams.map(\.leagueId))
        }
    }

    /// The Rating history is a bonus: a ranking XTTV cannot answer only hides it. The section is always open, so Ratings Central is asked once the entry is known.
    private func findRatingsCentralId(player: Player, leagueIds: [String]) {
        guard ratingHistoryEnabled, ratingsCentralId == nil, !leagueIds.isEmpty else { return }
        ratingsCentralIdTask?.cancel()
        ratingsCentralIdTask = Task {
            guard let result = try? await loadRatingsCentralId(player.id, leagueIds), !Task.isCancelled else { return }
            guard case .success(let success) = onEnum(of: result), let id = success.value as? String else { return }
            ratingsCentralId = id
            // The section is always open, so its Rating history loads straight away.
            updateContent { $0.ratingHistory = RatingHistorySectionUi(since: firstDay(of: .lastYear), shareEnabled: ratingHistoryShareEnabled) }
            startRatingHistory()
        }
    }

    /// The last 12 months run from this day a year ago, so a Rating update on that day still counts. Rating update dates are midnight UTC.
    private func firstDay(of span: RatingHistorySpan) -> Date? {
        switch span {
        case .all:
            return nil
        case .lastYear:
            // Calendar arithmetic, like Android's, so 29 February steps back to 28 February.
            let calendar = Calendar.current
            guard let yearAgo = calendar.date(byAdding: .year, value: -1, to: now()) else { return nil }
            var utc = Calendar(identifier: .gregorian)
            utc.timeZone = TimeZone(identifier: "UTC") ?? .gmt
            return utc.date(from: calendar.dateComponents([.year, .month, .day], from: yearAgo))
        }
    }

    private func startRatingHistory() {
        guard let ratingsCentralId else { return }
        ratingHistoryTask?.cancel()
        ratingHistoryTask = Task {
            updateContent { $0.ratingHistory?.history = .loading }
            guard let section = await loadSection({ try await self.loadRatingHistory(ratingsCentralId) }, map: { (history: RatingHistory?) in
                history?.toUi() ?? RatingHistoryUi(updates: [])
            }) else { return }
            updateContent { $0.ratingHistory?.history = section }
            reportVisit(of: section)
        }
    }

    /// Tells the Review prompt what this visit has seen. The view is counted off the main actor, and leaving waits for it.
    private func reportVisit(of section: SectionUiState<RatingHistoryUi>) {
        switch section {
        case .loaded(let history):
            // A history without a single Rating update shows an empty chart: nothing the user can have found useful.
            guard !history.updates.isEmpty, viewCounting == nil else { return }
            let visit = reviewVisit
            viewCounting = Task { await visit.ratingHistoryLoaded() }
        case .unavailable:
            reviewVisit.ratingHistoryUnavailable()
        case .loading:
            break
        }
    }

    /// Sections that fail together produce one snackbar (the controller drops a repeat). Its Retry reloads the sections that are unavailable now, not the ones that loaded.
    private func reportNoConnection() {
        if snackbar.show(.noConnection(onRetry: { [weak self] in self?.retryUnavailableSections() })) {
            analytics.noConnectionShown(screen: AnalyticsScreen.playerDetail)
        }
    }

    private func retryUnavailableSections() {
        guard case .content(let detail) = uiState else { return }
        if case .unavailable = detail.club { startClub() }
        if case .unavailable = detail.teams { startTeams() }
        if let history = detail.ratingHistory?.history, case .unavailable = history { startRatingHistory() }
    }

    private func updateContent(_ change: (inout PlayerDetailUi) -> Void) {
        guard case .content(var detail) = uiState else { return }
        change(&detail)
        uiState = .content(detail)
    }

    /// Nil when the load was cancelled, so the load that replaced it owns the section.
    private func loadSection<Item, Value: Equatable>(
        _ load: () async throws -> DataResult,
        map: (Item?) -> Value
    ) async -> SectionUiState<Value>? {
        do {
            let result = try await load()
            guard !Task.isCancelled else { return nil }
            switch onEnum(of: result) {
            case .success(let success): return .loaded(map(success.value as? Item))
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
}

/// One read of a Refresh: skipped for a section that has not loaded, and lost when it threw, which only a cancellation does.
private enum FreshRead {
    case skipped
    case read(DataResult)
    case lost

    init<Argument>(_ load: ((Argument) async throws -> DataResult)?, _ argument: Argument) async {
        guard let load else {
            self = .skipped
            return
        }
        do {
            self = .read(try await load(argument))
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

private extension PlayerClub {
    func toUi() -> PlayerClubUi {
        PlayerClubUi(clubName: clubName, associationName: associationCode)
    }
}

private extension RatingHistory {
    func toUi() -> RatingHistoryUi {
        RatingHistoryUi(updates: updates.map { update in
            RatingUpdateUi(
                date: Date(timeIntervalSince1970: TimeInterval(update.date.toEpochDays()) * 86_400),
                name: update.name,
                points: Int(update.after.points),
                deviation: Int(update.after.deviation),
                pointChange: Int(update.pointChange)
            )
        })
    }
}

private extension PlayerTeams {
    func toUi() -> PlayerTeamsUi {
        PlayerTeamsUi(teams: teams.map { PlayerTeamUi(id: $0.id, name: $0.name) }, rcPoints: rcPoints?.intValue, ageGroup: ageGroup)
    }
}
