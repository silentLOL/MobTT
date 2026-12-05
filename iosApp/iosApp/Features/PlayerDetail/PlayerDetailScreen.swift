import SwiftUI

struct PlayerDetailRoute: View {
    let onOpenClub: (String) -> Void
    let onOpenTeam: (String) -> Void

    @State private var viewModel: PlayerDetailViewModel
    /// Opened from the Rating history's explanation, so it is presented from that sheet.
    @State private var webPage: WebPage?
    @State private var share: ShareContent?
    @Environment(\.displayScale) private var displayScale

    init(playerId: String, onOpenClub: @escaping (String) -> Void, onOpenTeam: @escaping (String) -> Void) {
        self.onOpenClub = onOpenClub
        self.onOpenTeam = onOpenTeam
        _viewModel = State(initialValue: PlayerDetailViewModel(playerId: playerId))
    }

    var body: some View {
        PlayerDetailScreen(state: viewModel.uiState, onAction: viewModel.onAction, webPage: $webPage, onRefresh: viewModel.refresh)
            .onAppear { viewModel.screenShown() }
            .onAppear { viewModel.loadIfNeeded() }
            .task { await viewModel.observe() }
            .task {
                for await event in viewModel.events {
                    switch event {
                    case .openClub(let clubId): onOpenClub(clubId)
                    case .openTeam(let teamId): onOpenTeam(teamId)
                    case .openWebPage(let url): webPage = WebPage(url: url)
                    case .shareRatingHistory(let ratingHistory): share = shareContent(of: ratingHistory)
                    }
                }
            }
            .sheet(item: $share) { content in
                ShareSheetView(content: content)
                    .presentationDetents([.medium, .large])
            }
    }

    /// The picture with its short text; the text alone when the picture cannot be drawn.
    private func shareContent(of ratingHistory: RatingHistoryShare) -> ShareContent {
        let text = ratingHistory.content()
        return .choosing(textOnly: text, caption: text, image: ShareImage.render(link: ratingHistory.link, scale: displayScale) { RatingHistoryShareCardView(share: ratingHistory) })
    }
}

struct PlayerDetailScreen: View {
    let state: PlayerDetailUiState
    let onAction: (PlayerDetailAction) -> Void
    var webPage: Binding<WebPage?> = .constant(nil)
    /// Returns when the Refresh is over, so the native spinner ends then.
    var onRefresh: () async -> Void = {}

    var body: some View {
        switch state {
        case .loading:
            PlayerDetailSkeletonView(loadingLabel: String(localized: "player_detail_loading_cd"))
        case .unavailable:
            ScrollView {
                BatEmptyStateView(
                    icon: .search,
                    title: String(localized: "player_detail_unavailable_title"),
                    message: String(localized: "player_detail_unavailable_body")
                )
                .padding(BatSpacing.lg)
            }
            .onAppear { AccessibilityNotification.Announcement(String(localized: "player_detail_unavailable_body")).post() }
        case .content(let detail):
            ContentView(detail: detail, onAction: onAction, webPage: webPage, onRefresh: onRefresh)
        }
    }
}

private struct ContentView: View {
    let detail: PlayerDetailUi
    let onAction: (PlayerDetailAction) -> Void
    let webPage: Binding<WebPage?>
    let onRefresh: () async -> Void

    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                HStack(alignment: .top, spacing: BatSpacing.sm) {
                    Text(detail.playerName)
                        .batTextStyle(BatTypography.display)
                        .foregroundStyle(BatColor.textPrimary)
                        .frame(maxWidth: .infinity, alignment: .leading)
                        .accessibilityAddTraits(.isHeader)
                    BatFavoriteButtonView(
                        isFavorite: detail.isFavorite,
                        accessibilityText: detail.isFavorite
                            ? String(localized: "player_detail_favorite_remove_cd \(detail.playerName)")
                            : String(localized: "player_detail_favorite_add_cd \(detail.playerName)"),
                        accessibilityState: detail.isFavorite
                            ? String(localized: "core_favorite_on_state")
                            : String(localized: "core_favorite_off_state"),
                        action: { onAction(.favoriteClicked) }
                    )
                }
                if case .loaded(let teams) = detail.teams {
                    StatRowView(teams: teams)
                }
                ClubSectionView(club: detail.club, onAction: onAction)
                TeamsSectionView(teams: detail.teams, onAction: onAction)
                if let ratingHistory = detail.ratingHistory {
                    RatingHistorySectionView(
                        section: ratingHistory,
                        onRetry: { onAction(.ratingHistoryRetryClicked) },
                        onSpanChosen: { onAction(.ratingHistorySpanChosen($0)) },
                        onInfo: { onAction(.ratingInfoClicked) },
                        onShare: ratingHistory.canShare ? { onAction(.ratingHistoryShareClicked) } : nil
                    )
                }
            }
            .padding(BatSpacing.lg)
        }
        .scrollBounceBehavior(.always, axes: .vertical)
        .refreshable { await onRefresh() }
        .sheet(isPresented: Binding(get: { detail.ratingInfoShown }, set: { if !$0 { onAction(.ratingInfoDismissed) } })) {
            BatInfoSheetView(
                title: String(localized: "player_detail_rating_info_title"),
                message: String(localized: "player_detail_rating_info_body"),
                link: BatInfoSheetLink(title: String(localized: "player_detail_rating_info_link")) { onAction(.ratingInfoLinkClicked) },
                onDismiss: { onAction(.ratingInfoDismissed) }
            )
            .presentationDetents([.medium, .large])
            .sheet(item: webPage) { SafariView(url: $0.url).ignoresSafeArea() }
        }
    }
}

private struct StatRowView: View {
    let teams: PlayerTeamsUi

    var body: some View {
        if teams.rcPoints != nil || teams.ageGroup != nil {
            HStack(spacing: BatSpacing.lg) {
                if let rcPoints = teams.rcPoints {
                    BatStatView(label: String(localized: "player_detail_rc_label"), value: String(rcPoints))
                }
                if let ageGroup = teams.ageGroup {
                    BatStatView(label: String(localized: "player_detail_age_group_label"), value: ageGroup)
                }
            }
        }
    }
}

/// Hidden once loaded when XTTV no longer resolves the Club.
private struct ClubSectionView: View {
    let club: SectionUiState<PlayerClubUi?>
    let onAction: (PlayerDetailAction) -> Void

    var body: some View {
        if club != .loaded(nil) {
            VStack(alignment: .leading, spacing: BatSpacing.sm) {
                BatSectionHeaderView(title: String(localized: "player_detail_club_title"))
                SectionStateView(
                    section: club,
                    loadingLabel: String(localized: "player_detail_club_loading_cd"),
                    unavailableText: String(localized: "player_detail_club_unavailable_body"),
                    onRetry: { onAction(.clubRetryClicked) },
                    skeleton: { ClubSectionSkeletonView(loadingLabel: String(localized: "player_detail_club_loading_cd")) }
                ) { loaded in
                    if let loaded {
                        LinkRowView(title: loaded.clubName, detail: loaded.associationName) { onAction(.clubClicked) }
                    }
                }
            }
        }
    }
}

/// Hidden once loaded when no lineup of the Club lists the Player.
private struct TeamsSectionView: View {
    let teams: SectionUiState<PlayerTeamsUi>
    let onAction: (PlayerDetailAction) -> Void

    var body: some View {
        if !isLoadedEmpty {
            VStack(alignment: .leading, spacing: BatSpacing.sm) {
                BatSectionHeaderView(title: String(localized: "player_detail_teams_title"))
                SectionStateView(
                    section: teams,
                    loadingLabel: String(localized: "player_detail_teams_loading_cd"),
                    unavailableText: String(localized: "player_detail_teams_unavailable_body"),
                    onRetry: { onAction(.teamsRetryClicked) },
                    skeleton: { TeamsSectionSkeletonView(loadingLabel: String(localized: "player_detail_teams_loading_cd")) }
                ) { loaded in
                    VStack(alignment: .leading, spacing: BatSpacing.sm) {
                        ForEach(loaded.teams) { team in
                            LinkRowView(title: team.name, detail: nil) { onAction(.teamClicked(id: team.id)) }
                        }
                    }
                }
            }
        }
    }

    private var isLoadedEmpty: Bool {
        if case .loaded(let loaded) = teams { return loaded.teams.isEmpty }
        return false
    }
}

private struct LinkRowView: View {
    let title: String
    let detail: String?
    let onTap: () -> Void

    var body: some View {
        BatCardView(padding: BatSpacing.md, onTap: onTap) {
            VStack(alignment: .leading, spacing: 0) {
                Text(title)
                    .batTextStyle(BatTypography.bodyStrong)
                    .foregroundStyle(BatColor.textPrimary)
                if let detail {
                    Text(detail)
                        .batTextStyle(BatTypography.caption)
                        .foregroundStyle(BatColor.textSecondary)
                }
            }
            .frame(maxWidth: .infinity, minHeight: BatSizing.minTouchTarget, alignment: .leading)
        }
    }
}

#Preview("Loading") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .loading, onAction: { _ in })
    }
}

#Preview("Unavailable") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .unavailable, onAction: { _ in })
    }
}

#Preview("Loaded") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .content(PlayerDetailPreviewData.loaded), onAction: { _ in })
    }
}

#Preview("Favorite") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .content(PlayerDetailPreviewData.favorite), onAction: { _ in })
    }
}

#Preview("Rating history") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .content(PlayerDetailPreviewData.withRatingHistory), onAction: { _ in })
    }
}

#Preview("Sections loading") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .content(PlayerDetailPreviewData.sectionsLoading), onAction: { _ in })
    }
}

#Preview("Sections unavailable") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .content(PlayerDetailPreviewData.sectionsUnavailable), onAction: { _ in })
    }
}

#Preview("No Teams") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .content(PlayerDetailPreviewData.noTeams), onAction: { _ in })
    }
}

#Preview("No Club") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .content(PlayerDetailPreviewData.noClub), onAction: { _ in })
    }
}

#Preview("Long names") {
    BatPreviewMatrix {
        PlayerDetailScreen(state: .content(PlayerDetailPreviewData.longNames), onAction: { _ in })
    }
}
