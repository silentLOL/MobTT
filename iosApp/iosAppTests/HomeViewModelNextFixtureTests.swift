import Foundation
import Shared
import Testing

@testable import MobTT

/// A card with no Next Fixture, for tests that do not look at the lines.
let noNextFixture: DataResult = DataResultSuccess<HomeNextFixture>(value: nil)

@MainActor
struct HomeViewModelNextFixtureTests {
    private let association = Association(id: "w", name: "WTTV", code: "WTTV")
    private let unavailable: DataResult = DataResultUnavailable(error: DataUnavailable(message: "down", cause: nil))

    private func fixture(_ id: String) -> Fixture {
        Fixture(
            id: id,
            homeTeamId: "t1",
            homeTeamName: "Olympic 1",
            awayTeamId: "t9",
            awayTeamName: "VÖEST 1",
            startsAt: KotlinInstant.companion.fromEpochMilliseconds(epochMilliseconds: 1_800_000_000_000),
            venue: nil,
            status: FixtureStatusScheduled.shared
        )
    }

    private func scheduled(_ id: String, teamName: String? = nil, clubName: String? = nil) -> HomeNextFixture {
        HomeNextFixture(
            next: NextFixtureScheduled(fixture: fixture(id), opponentName: "VÖEST 1", isHome: true),
            teamName: teamName,
            clubName: clubName
        )
    }

    private func line(_ id: String, teamName: String? = nil, clubName: String? = nil) -> HomeLineState {
        .loaded(HomeFixtureLineUi(
            next: .scheduled(
                opponentName: "VÖEST 1",
                startsAt: Date(timeIntervalSince1970: 1_800_000_000),
                venue: nil,
                isHome: true
            ),
            fixtureId: id,
            teamName: teamName,
            clubName: clubName
        ))
    }

    private func success(_ value: HomeNextFixture?) -> DataResult {
        DataResultSuccess<HomeNextFixture>(value: value)
    }

    private func cardKey(_ card: Favorite) -> String {
        switch onEnum(of: card) {
        case .player(let favorite): "player-\(favorite.id)"
        case .club(let favorite): "club-\(favorite.id)"
        case .team(let favorite): "team-\(favorite.id)"
        }
    }

    private func resolved(_ favorites: [ResolvedFavorite]) -> DataResult {
        DataResultSuccess(value: favorites as NSArray)
    }

    private let team = ResolvedFavorite(favorite: FavoriteTeam(id: "t1"), name: "Olympic 1", detail: "TTC Olympic")
    private let club = ResolvedFavorite(favorite: FavoriteClub(id: "c2"), name: "Nussdorf TTC", detail: "WTTV")
    private let player = ResolvedFavorite(favorite: FavoritePlayer(id: "p3"), name: "Anna Gruber", detail: "TTC Olympic")

    private var myClub: DataResult {
        DataResultSuccess(value: UserContextMyClub(club: Club(id: "c1", name: "TTC Olympic", associationId: "w"), association: association))
    }

    private func makeViewModel(
        resolved: [DataResult],
        analytics: any AnalyticsTracker = NoOpAnalyticsTracker(),
        snackbar: SnackbarController? = nil,
        loadNextFixture: @escaping (Favorite) async throws -> DataResult
    ) -> HomeViewModel {
        HomeViewModel(
            observeUserContext: finite([myClub]),
            observeHomeFavorites: finite(resolved),
            observeFavorites: finite([Set<AnyHashable>()]),
            loadNextFixture: loadNextFixture,
            addFavorite: { _ in },
            removeFavorite: { _ in },
            playerLoaders: PlayerDrillDownFixtures().loaders,
            searchClubs: { _ in .loaded([]) },
            snackbar: snackbar ?? SnackbarController(),
            analytics: analytics
        )
    }

    private func finite<T>(_ values: [T]) -> AsyncStream<T> {
        AsyncStream { continuation in
            values.forEach { continuation.yield($0) }
            continuation.finish()
        }
    }

    @Test func theHeroAndEveryFavoriteKindShowTheirOwnLine() async {
        let viewModel = makeViewModel(resolved: [resolved([team, club, player])]) { card in
            switch self.cardKey(card) {
            case "club-c1": self.success(self.scheduled("f-hero", teamName: "Olympic 2"))
            case "team-t1": self.success(self.scheduled("f-team"))
            case "club-c2": self.success(self.scheduled("f-club", teamName: "Nussdorf 1"))
            default: self.success(self.scheduled("f-player", teamName: "Olympic 1", clubName: "TTC Olympic"))
            }
        }

        await viewModel.observe()
        await waitUntil { viewModel.uiState.lines.count == 4 && !viewModel.uiState.lines.values.contains(.loading) }

        let state = viewModel.uiState
        #expect(state.heroLine == line("f-hero", teamName: "Olympic 2"))
        #expect(state.line(for: "team-t1") == line("f-team"))
        #expect(state.line(for: "club-c2") == line("f-club", teamName: "Nussdorf 1"))
        #expect(state.line(for: "player-p3") == line("f-player", teamName: "Olympic 1", clubName: "TTC Olympic"))
    }

    @Test func aFreeWeekIsALineWithoutAFixture() async {
        let viewModel = makeViewModel(resolved: [resolved([team])]) { _ in
            self.success(HomeNextFixture(next: NextFixtureFreeWeek.shared, teamName: nil, clubName: nil))
        }

        await viewModel.observe()
        await waitUntil { viewModel.uiState.line(for: "team-t1") != .loading }

        #expect(viewModel.uiState.line(for: "team-t1") == .loaded(HomeFixtureLineUi(next: .freeWeek, fixtureId: nil, teamName: nil, clubName: nil)))
    }

    @Test func aCardShowsALoadingLineUntilItsFixtureArrivesAndEachCardLoadsOnItsOwn() async {
        let (gate, open) = AsyncStream<Void>.makeStream()
        let viewModel = makeViewModel(resolved: [resolved([team, club])]) { card in
            if self.cardKey(card) == "team-t1" {
                for await _ in gate { break }
            }
            return self.success(self.scheduled("f-\(self.cardKey(card))"))
        }

        await viewModel.observe()
        await waitUntil { viewModel.uiState.line(for: "club-c2") != .loading }

        #expect(viewModel.uiState.line(for: "team-t1") == .loading)
        #expect(viewModel.uiState.line(for: "club-c2") == line("f-club-c2"))
        #expect(!viewModel.uiState.isLoading)
        open.yield()
        await waitUntil { viewModel.uiState.line(for: "team-t1") != .loading }

        #expect(viewModel.uiState.line(for: "team-t1") == line("f-team-t1"))
    }

    @Test func aLineThatFailsToLoadIsHiddenWithoutASnackbarWhileTheOthersStay() async {
        let snackbar = SnackbarController()
        let viewModel = makeViewModel(resolved: [resolved([team, club])], snackbar: snackbar) { card in
            self.cardKey(card) == "team-t1" ? self.unavailable : self.success(self.scheduled("f-club"))
        }

        await viewModel.observe()
        await waitUntil { !viewModel.uiState.lines.values.contains(.loading) && viewModel.uiState.lines.count == 3 }

        #expect(viewModel.uiState.line(for: "team-t1") == .hidden)
        #expect(viewModel.uiState.line(for: "club-c2") == line("f-club"))
        #expect(viewModel.uiState.heroLine == line("f-club"))
        #expect(snackbar.messages.isEmpty)
    }

    @Test func aCardThatHasAlreadyLoadedKeepsItsLineWhenAnotherIsAdded() async {
        var loads: [String] = []
        let viewModel = makeViewModel(resolved: [resolved([team]), resolved([team, club])]) { card in
            loads.append(self.cardKey(card))
            return self.success(self.scheduled("f-\(self.cardKey(card))"))
        }

        await viewModel.observe()
        await waitUntil { viewModel.uiState.line(for: "club-c2") != .hidden && viewModel.uiState.lines.count == 3 && !viewModel.uiState.lines.values.contains(.loading) }

        #expect(loads.filter { $0 == "team-t1" }.count == 1)
        #expect(loads.filter { $0 == "club-c2" }.count == 1)
    }

    @Test func aRemovedFavoriteTakesItsLineWithIt() async {
        let viewModel = makeViewModel(resolved: [resolved([team, club]), resolved([team])]) { card in
            self.success(self.scheduled("f-\(self.cardKey(card))"))
        }

        await viewModel.observe()
        await waitUntil { viewModel.uiState.lines.keys.sorted() == ["club-c1", "team-t1"] && !viewModel.uiState.lines.values.contains(.loading) }

        #expect(viewModel.uiState.lines.keys.sorted() == ["club-c1", "team-t1"])
    }

    @Test func tappingTheLineOpensTheFixtureAndIsReportedWhileTheCardStillOpensTheClub() async {
        let analytics = RecordingAnalyticsTracker()
        let viewModel = makeViewModel(resolved: [resolved([])], analytics: analytics) { _ in noNextFixture }
        var iterator = viewModel.events.makeAsyncIterator()

        viewModel.onAction(.nextFixtureClicked(fixtureId: "f1"))
        viewModel.onAction(.heroClubClicked(id: "c1"))

        guard case .openFixture(let fixtureId) = await iterator.next() else {
            Issue.record("Expected openFixture")
            return
        }
        guard case .openClub(let clubId) = await iterator.next() else {
            Issue.record("Expected openClub")
            return
        }
        #expect(fixtureId == "f1")
        #expect(clubId == "c1")
        #expect(analytics.events == [
            LoggedEvent("detail_opened", ["kind": "fixture", "id": "f1", "from": "home"]),
            LoggedEvent("detail_opened", ["kind": "club", "id": "c1", "from": "home"]),
        ])
    }

    @Test func aSuccessfulPullReplacesAllLinesAndHidesACardWithoutOne() async {
        let viewModel = makeViewModel(resolved: [resolved([team])]) { _ in self.success(self.scheduled("old")) }
        await viewModel.observe()
        await waitUntil { !viewModel.uiState.lines.values.contains(.loading) && viewModel.uiState.lines.count == 2 }
        let refreshed = HomeViewModel(
            observeUserContext: finite([myClub]),
            observeHomeFavorites: finite([resolved([team])]),
            observeFavorites: finite([Set<AnyHashable>()]),
            refreshHome: {
                DataResultSuccess(value: HomeContent(
                    userContext: UserContextMyClub(club: Club(id: "c1", name: "TTC Olympic", associationId: "w"), association: self.association),
                    favorites: [self.team],
                    nextFixtures: [
                        HomeCardFixture(card: FavoriteClub(id: "c1"), nextFixture: self.scheduled("new")),
                        HomeCardFixture(card: FavoriteTeam(id: "t1"), nextFixture: nil),
                    ]
                ))
            },
            loadNextFixture: { _ in self.success(self.scheduled("old")) },
            addFavorite: { _ in },
            removeFavorite: { _ in },
            playerLoaders: PlayerDrillDownFixtures().loaders,
            searchClubs: { _ in .loaded([]) },
            snackbar: SnackbarController(),
            analytics: NoOpAnalyticsTracker()
        )
        await refreshed.observe()
        await waitUntil { !refreshed.uiState.lines.values.contains(.loading) && refreshed.uiState.lines.count == 2 }
        #expect(refreshed.uiState.heroLine == line("old"))

        await refreshed.refresh()

        #expect(refreshed.uiState.heroLine == line("new"))
        #expect(refreshed.uiState.line(for: "team-t1") == .hidden)
    }

    @Test func aFailedPullKeepsTheOldCardsAndLinesAndShowsTheSnackbar() async {
        let snackbar = SnackbarController()
        let viewModel = HomeViewModel(
            observeUserContext: finite([myClub]),
            observeHomeFavorites: finite([resolved([team])]),
            observeFavorites: finite([Set<AnyHashable>()]),
            refreshHome: { self.unavailable },
            loadNextFixture: { _ in self.success(self.scheduled("old")) },
            addFavorite: { _ in },
            removeFavorite: { _ in },
            playerLoaders: PlayerDrillDownFixtures().loaders,
            searchClubs: { _ in .loaded([]) },
            snackbar: snackbar,
            analytics: NoOpAnalyticsTracker()
        )
        await viewModel.observe()
        await waitUntil { !viewModel.uiState.lines.values.contains(.loading) && viewModel.uiState.lines.count == 2 }
        let before = viewModel.uiState

        await viewModel.refresh()

        #expect(viewModel.uiState == before)
        #expect(viewModel.uiState.heroLine == line("old"))
        #expect(snackbar.messages == [.refreshFailed()])
    }
}
