import SwiftUI

struct HomeRoute: View {
    let onChooseMyPlayer: () -> Void
    let onChooseMyClub: () -> Void
    let onOpenClub: (String) -> Void
    let onOpenTeam: (String) -> Void
    let onOpenPlayer: (String) -> Void
    let onOpenFixture: (String) -> Void

    @State private var viewModel = HomeViewModel()

    var body: some View {
        HomeScreen(state: viewModel.uiState, onAction: viewModel.onAction, onRefresh: viewModel.refresh)
            .onAppear { viewModel.screenShown() }
            .task { await viewModel.observe() }
            .task {
                for await event in viewModel.events {
                    switch event {
                    case .chooseMyPlayer: onChooseMyPlayer()
                    case .chooseMyClub: onChooseMyClub()
                    case .openClub(let clubId): onOpenClub(clubId)
                    case .openTeam(let teamId): onOpenTeam(teamId)
                    case .openPlayer(let playerId): onOpenPlayer(playerId)
                    case .openFixture(let fixtureId): onOpenFixture(fixtureId)
                    }
                }
            }
    }
}

struct HomeScreen: View {
    let state: HomeUiState
    let onAction: (HomeAction) -> Void
    /// Returns when the Refresh is over, so the native spinner ends then.
    var onRefresh: () async -> Void = {}

    private func openAction(for favorite: HomeFavoriteUi) -> (() -> Void)? {
        switch favorite.kind {
        case .club: { onAction(.favoriteClubClicked(id: favorite.entityId)) }
        case .team: { onAction(.favoriteTeamClicked(id: favorite.entityId)) }
        case .player: { onAction(.favoritePlayerClicked(id: favorite.entityId)) }
        }
    }

    var body: some View {
        if state.isLoading {
            HomeSkeletonView(loadingLabel: String(localized: "home_loading_cd"))
        } else {
            content
        }
    }

    private var content: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                MySelectionView(
                    selection: state.selection,
                    onChooseClick: { onAction(.chooseClicked) },
                    onPlayerClick: { onAction(.heroPlayerClicked(id: $0)) },
                    onClubClick: { onAction(.heroClubClicked(id: $0)) },
                    line: state.heroLine,
                    onFixtureClick: { onAction(.nextFixtureClicked(fixtureId: $0)) }
                )
                VStack(alignment: .leading, spacing: 0) {
                    BatSectionHeaderView(
                        title: String(localized: "home_favorites_title"),
                        actionLabel: String(localized: "home_favorites_add_button"),
                        onAction: { onAction(.addFavoriteClicked) }
                    )
                    if state.favorites.isEmpty {
                        Text("home_favorites_empty_body")
                            .batTextStyle(BatTypography.body)
                            .foregroundStyle(BatColor.textSecondary)
                    }
                    VStack(spacing: BatSpacing.sm) {
                        ForEach(state.favorites) { favorite in
                            FavoriteRowView(
                                favorite: favorite,
                                onClick: openAction(for: favorite),
                                line: state.line(for: favorite.id),
                                onFixtureClick: { onAction(.nextFixtureClicked(fixtureId: $0)) }
                            )
                        }
                    }
                }
            }
            .padding(BatSpacing.lg)
        }
        .scrollBounceBehavior(.always, axes: .vertical)
        .refreshable { await onRefresh() }
        .confirmationDialog(
            String(localized: "home_choose_dialog_title"),
            isPresented: Binding(get: { state.isChoosingHero }, set: { if !$0 { onAction(.chooseDismissed) } }),
            titleVisibility: .visible
        ) {
            Button(String(localized: "home_choose_player_button")) { onAction(.choosePlayerClicked) }
            Button(String(localized: "home_choose_club_button")) { onAction(.chooseClubClicked) }
            Button(String(localized: "core_cancel_button"), role: .cancel) {}
        }
        .sheet(isPresented: Binding(get: { state.picker != nil }, set: { if !$0 { onAction(.pickerDismissed) } })) {
            if let picker = state.picker {
                FavoritePickerView(
                    picker: picker,
                    onQueryChange: { onAction(.pickerQueryChanged($0)) },
                    onBrowsePlayersClick: { onAction(.browsePlayersClicked) },
                    onDrillDownQueryChange: { onAction(.pickerQueryChanged($0)) },
                    onDrillDownEntryClick: { onAction(.pickerDrillDownEntryClicked(id: $0)) },
                    onDrillDownBack: { onAction(.pickerDrillDownBackClicked) },
                    onClubClick: { onAction(.pickerClubClicked(id: $0)) },
                    onDismiss: { onAction(.pickerDismissed) }
                )
                .presentationDetents([.fraction(0.75), .large])
                .presentationDragIndicator(.visible)
                .presentationBackground(BatColor.background)
            }
        }
    }
}

private let loadedState = HomeUiState(
    selection: .player(name: "Michael Huber", clubName: "TTC Olympic", associationName: "WTTV", playerId: "huber"),
    favorites: [
        HomeFavoriteUi(kind: .player, entityId: "gruber", name: "Anna Gruber", detail: "TTC Olympic"),
        HomeFavoriteUi(kind: .club, entityId: "nussdorf", name: "Nussdorf TTC", detail: "WTTV"),
        HomeFavoriteUi(kind: .team, entityId: "olympic-1", name: "TTC Olympic 1", detail: "TTC Olympic"),
    ]
)

private let previewTeamLine = HomeFixtureLineUi(
    next: .scheduled(opponentName: "SK VÖEST Wien 1", startsAt: Date(timeIntervalSince1970: 1_800_000_000), venue: nil, isHome: true),
    fixtureId: "f1",
    teamName: nil,
    clubName: nil
)

#Preview("Next Fixtures") {
    BatPreviewMatrix {
        HomeScreen(
            state: HomeUiState(
                selection: loadedState.selection,
                favorites: loadedState.favorites,
                lines: [
                    "player-huber": .loaded(HomeFixtureLineUi(
                        next: previewTeamLine.next,
                        fixtureId: "f1",
                        teamName: "Olympic 1",
                        clubName: "TTC Olympic"
                    )),
                    "player-gruber": .loading,
                    "club-nussdorf": .loaded(HomeFixtureLineUi(next: previewTeamLine.next, fixtureId: "f2", teamName: "Nussdorf 2", clubName: nil)),
                    "team-olympic-1": .loaded(HomeFixtureLineUi(next: .freeWeek, fixtureId: nil, teamName: nil, clubName: nil)),
                ]
            ),
            onAction: { _ in }
        )
    }
}

#Preview("Loading") {
    BatPreviewMatrix {
        HomeScreen(state: HomeUiState(isLoading: true), onAction: { _ in })
    }
}

#Preview("Empty") {
    BatPreviewMatrix {
        HomeScreen(state: HomeUiState(), onAction: { _ in })
    }
}

#Preview("Loaded") {
    BatPreviewMatrix {
        HomeScreen(state: loadedState, onAction: { _ in })
    }
}

#Preview("Refreshing") {
    BatPreviewMatrix {
        HomeScreen(
            state: HomeUiState(selection: loadedState.selection, favorites: loadedState.favorites, isRefreshing: true),
            onAction: { _ in }
        )
    }
}

#Preview("Long name") {
    BatPreviewMatrix {
        HomeScreen(
            state: HomeUiState(
                selection: .player(
                    name: "Katharina Habsburg-Lothringen-Esterházy",
                    clubName: "Union Tischtennisclub St. Pölten Nord-West",
                    associationName: "NÖTTV",
                    playerId: "p2"
                ),
                favorites: [
                    HomeFavoriteUi(
                        kind: .player,
                        entityId: "pichler",
                        name: "Katharina Habsburg-Lothringen-Esterházy",
                        detail: "Union Tischtennisclub St. Pölten Nord-West"
                    ),
                ]
            ),
            onAction: { _ in }
        )
    }
}

#Preview("My Club") {
    BatPreviewMatrix {
        HomeScreen(
            state: HomeUiState(
                selection: .club(name: "Nussdorf TTC", associationName: "WTTV", clubId: "nussdorf"),
                favorites: loadedState.favorites
            ),
            onAction: { _ in }
        )
    }
}
