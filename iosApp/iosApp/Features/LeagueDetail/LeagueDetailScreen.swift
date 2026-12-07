import SwiftUI

struct LeagueDetailRoute: View {
    @State private var viewModel: LeagueDetailViewModel

    let onOpenTeam: (_ teamId: String) -> Void
    let onOpenFixture: (_ fixtureId: String) -> Void
    let onOpenPlayer: (_ playerId: String) -> Void
    @State private var share: ShareContent?
    @Environment(\.displayScale) private var displayScale

    init(
        leagueId: String,
        highlightTeamId: String?,
        openedFromTeamId: String?,
        onOpenTeam: @escaping (_ teamId: String) -> Void,
        onOpenFixture: @escaping (_ fixtureId: String) -> Void,
        onOpenPlayer: @escaping (_ playerId: String) -> Void,
        reportsScreenView: Bool = true
    ) {
        self.onOpenTeam = onOpenTeam
        self.onOpenFixture = onOpenFixture
        self.onOpenPlayer = onOpenPlayer
        _viewModel = State(initialValue: LeagueDetailViewModel(
            leagueId: leagueId,
            highlightTeamId: highlightTeamId,
            openedFromTeamId: openedFromTeamId,
            reportsScreenView: reportsScreenView
        ))
    }

    var body: some View {
        LeagueDetailScreen(state: viewModel.uiState, onAction: viewModel.onAction, onRefresh: viewModel.refresh)
            .onAppear { viewModel.screenShown() }
            .onAppear { viewModel.loadIfNeeded() }
            .task {
                for await event in viewModel.events {
                    switch event {
                    case .openTeam(let teamId): onOpenTeam(teamId)
                    case .openFixture(let fixtureId): onOpenFixture(fixtureId)
                    case .openPlayer(let playerId): onOpenPlayer(playerId)
                    case .shareLeagueTable(let table): share = shareContent(of: table)
                    }
                }
            }
            .sheet(item: $share) { content in
                ShareSheetView(content: content)
                    .presentationDetents([.medium, .large])
            }
    }

    /// The picture with its short text; the text alone when the picture cannot be drawn.
    private func shareContent(of table: LeagueTableShare) -> ShareContent {
        let text = table.content()
        return .choosing(textOnly: text, caption: text, image: ShareImage.render(link: table.link, scale: displayScale) { LeagueTableShareCardView(share: table) })
    }
}

struct LeagueDetailScreen: View {
    let state: LeagueDetailUiState
    let onAction: (LeagueDetailAction) -> Void
    /// Returns when the Refresh is over, so the native spinner ends then.
    var onRefresh: () async -> Void = {}

    var body: some View {
        switch state {
        case .loading:
            LeagueDetailSkeletonView(loadingLabel: String(localized: "league_detail_loading_cd"))
        case .error:
            ScrollView {
                VStack(spacing: BatSpacing.md) {
                    BatEmptyStateView(
                        icon: .club,
                        title: String(localized: "league_detail_error_title"),
                        message: String(localized: "league_detail_error_body")
                    )
                    BatPrimaryButtonView(title: String(localized: "league_detail_error_retry_button")) {
                        onAction(.retryClicked)
                    }
                }
                .padding(BatSpacing.lg)
            }
            .onAppear { AccessibilityNotification.Announcement(String(localized: "league_detail_error_body")).post() }
        case .content(let detail):
            ContentView(detail: detail, onAction: onAction, onRefresh: onRefresh)
        }
    }
}

private struct ContentView: View {
    let detail: LeagueDetailUi
    let onAction: (LeagueDetailAction) -> Void
    let onRefresh: () async -> Void

    /// Each page reports how far it is scrolled (clamped to the hero's height), so the hero scrolls away with the
    /// page that is shown while the tab strip stays pinned below it. A page keeps its own offset.
    @State private var scrollOffsets: [LeagueDetailTab: CGFloat] = [:]
    @State private var heroHeight: CGFloat = 0
    @State private var tabRowHeight: CGFloat = 0

    private var collapse: CGFloat { min(scrollOffsets[detail.selectedTab] ?? 0, heroHeight) }

    private var highlightBadge: String {
        detail.highlightIsMyTeam ? String(localized: "league_detail_my_team_badge") : String(localized: "team_detail_this_team_badge")
    }

    /// The Share button belongs to the League table, so it shows on that tab only.
    private var showsShare: Bool { detail.canShare && detail.selectedTab == .standings }

    private var tabTitles: [String] {
        LeagueDetailTab.allCases.map(\.title)
    }

    var body: some View {
        ZStack(alignment: .top) {
            TabView(selection: Binding(get: { detail.selectedTab }, set: { onAction(.tabSelected($0)) })) {
                ForEach(LeagueDetailTab.allCases, id: \.self) { tab in
                    page(tab).tag(tab)
                }
            }
            .tabViewStyle(.page(indexDisplayMode: .never))
            header
                .offset(y: -collapse)
        }
    }

    private var header: some View {
        VStack(spacing: 0) {
            BatHeroCardView {
                VStack(alignment: .leading, spacing: BatSpacing.sm) {
                    BatHeroPillRowView(text: String(localized: "league_detail_hero_overline")) {
                        if showsShare {
                            BatIconButtonView(icon: .share, accessibilityText: String(localized: "league_detail_table_share_button_cd")) { onAction(.shareClicked) }
                        }
                    }
                    Text(detail.leagueName)
                        .batTextStyle(BatTypography.display)
                        .foregroundStyle(BatColor.onHero)
                }
                .frame(maxWidth: .infinity, alignment: .leading)
                // The Share button keeps its own element, so the hero's text is not combined with it.
                .accessibilityElement(children: showsShare ? .contain : .combine)
            }
            .padding(BatSpacing.lg)
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { heroHeight = $0 }
            BatTabRowView(
                options: tabTitles,
                selectedIndex: LeagueDetailTab.allCases.firstIndex(of: detail.selectedTab) ?? 0,
                onSelect: { onAction(.tabSelected(LeagueDetailTab.allCases[$0])) }
            )
            .onGeometryChange(for: CGFloat.self) { $0.size.height } action: { tabRowHeight = $0 }
        }
    }

    private func page(_ tab: LeagueDetailTab) -> some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                switch tab {
                case .standings: standings
                case .fixtures: fixtures
                case .ranking:
                    PlayerRankingSectionView(
                        ranking: detail.ranking,
                        isMyPlayer: detail.isMyPlayer,
                        onPlayerTap: { onAction(.playerClicked(playerId: $0)) },
                        isThisTeam: detail.isThisTeam,
                        teamBadge: highlightBadge
                    )
                }
            }
            .padding(BatSpacing.lg)
        }
        .scrollBounceBehavior(.always, axes: .vertical)
        .refreshable { await onRefresh() }
        .contentMargins(.top, heroHeight + tabRowHeight, for: .scrollContent)
        .contentMargins(.top, heroHeight + tabRowHeight, for: .scrollIndicators)
        .onScrollGeometryChange(for: CGFloat.self) { geometry in
            geometry.contentOffset.y + geometry.contentInsets.top
        } action: { _, offset in
            scrollOffsets[tab] = max(0, offset)
        }
    }

    @ViewBuilder private var standings: some View {
        if detail.standings.isEmpty {
            SectionMessageView(key: "league_detail_standing_empty_body")
        } else {
            BatListView {
                ForEach(Array(detail.standings.enumerated()), id: \.element.id) { index, row in
                    BatListRowView(
                        title: row.teamName,
                        leadingText: "\(row.position)",
                        supportingText: String(localized: "team_detail_standing_stats_label \(row.played) \(row.points)"),
                        badge: row.isThisTeam ? highlightBadge : nil,
                        isStriped: !index.isMultiple(of: 2),
                        isHighlighted: row.isThisTeam,
                        accessibilityText: row.isThisTeam
                            ? (detail.highlightIsMyTeam
                                ? String(localized: "league_detail_standing_row_my_team_cd \(row.position) \(row.teamName) \(row.played) \(row.points)")
                                : String(localized: "team_detail_standing_row_this_team_cd \(row.position) \(row.teamName) \(row.played) \(row.points)"))
                            : String(localized: "team_detail_standing_row_cd \(row.position) \(row.teamName) \(row.played) \(row.points)"),
                        action: row.opensTeam ? { onAction(.teamClicked(teamId: row.id)) } : nil
                    )
                }
            }
        }
    }

    private var fixtures: some View {
        SectionStateView(
            section: detail.fixtures,
            loadingLabel: String(localized: "league_detail_fixtures_loading_cd"),
            unavailableText: String(localized: "league_detail_fixtures_unavailable_body"),
            skeleton: { FixturesPageSkeletonView(loadingLabel: String(localized: "league_detail_fixtures_loading_cd")) }
        ) { all in
            if all.isEmpty {
                SectionMessageView(key: "league_detail_fixtures_empty_body")
            } else {
                BatSegmentedControlView(
                    options: [
                        String(localized: "league_detail_fixtures_upcoming_label"),
                        String(localized: "league_detail_fixtures_played_label"),
                    ],
                    selectedIndex: detail.shownFixtureList == .upcoming ? 0 : 1,
                    onSelect: { onAction(.fixtureListSelected($0 == 0 ? .upcoming : .played)) }
                )
                .padding(.bottom, BatSpacing.sm)
                if detail.canFilterToTeam {
                    Toggle(
                        detail.highlightIsMyTeam
                            ? LocalizedStringKey("league_detail_only_my_team_fixtures_label")
                            : LocalizedStringKey("league_detail_only_team_fixtures_label"),
                        isOn: Binding(
                            get: { detail.onlyTeamFixtures },
                            set: { onAction(.onlyTeamFixturesToggled($0)) }
                        )
                    )
                    .batTextStyle(BatTypography.body)
                    .foregroundStyle(BatColor.textPrimary)
                    .tint(BatColor.brand)
                    .padding(.vertical, BatSpacing.sm)
                }
                if detail.visibleFixtures.isEmpty {
                    SectionMessageView(
                        key: detail.shownFixtureList == .upcoming
                            ? "league_detail_fixtures_upcoming_empty_body"
                            : "league_detail_fixtures_played_empty_body"
                    )
                } else {
                    BatListView {
                        ForEach(Array(detail.visibleFixtures.enumerated()), id: \.element.id) { index, fixture in
                            FixtureRowView(
                                row: fixture,
                                isStriped: !index.isMultiple(of: 2),
                                showsThisTeam: !detail.onlyTeamFixtures,
                                highlightBadge: highlightBadge,
                                onTap: { onAction(.fixtureInfoClicked(fixtureId: fixture.id)) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private extension LeagueDetailTab {
    var title: String {
        switch self {
        case .fixtures: String(localized: "league_detail_fixtures_title")
        case .standings: String(localized: "league_detail_standing_title")
        case .ranking: String(localized: "league_detail_ranking_title")
        }
    }
}

#Preview("Loading") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .loading, onAction: { _ in })
    }
}

#Preview("Error") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .error, onAction: { _ in })
    }
}

#Preview("Loaded") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.loaded), onAction: { _ in })
    }
}

#Preview("Fixtures") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.fixturesTab), onAction: { _ in })
    }
}

#Preview("Fixtures played") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.fixturesPlayed), onAction: { _ in })
    }
}

#Preview("Fixtures nothing upcoming") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.fixturesNothingUpcoming), onAction: { _ in })
    }
}

#Preview("Fixtures upcoming empty") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.fixturesUpcomingEmpty), onAction: { _ in })
    }
}

#Preview("Fixtures loading") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.fixturesLoading), onAction: { _ in })
    }
}

#Preview("Ranking") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.withRanking), onAction: { _ in })
    }
}

#Preview("Highlighted Team") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.highlighted), onAction: { _ in })
    }
}

#Preview("Only Team Fixtures") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.onlyTeamFixtures), onAction: { _ in })
    }
}

#Preview("Empty") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.empty), onAction: { _ in })
    }
}

#Preview("Long names") {
    BatPreviewMatrix {
        LeagueDetailScreen(state: .content(LeagueDetailPreviewData.longNames), onAction: { _ in })
    }
}
