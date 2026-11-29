import SwiftUI

/// The League screen before the League is known: the hero card and the standings.
struct LeagueDetailSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                BatSkeletonBlockView().frame(height: BatSizing.chartHeight / 2)
                VStack(alignment: .leading, spacing: BatSpacing.sm) {
                    BatSkeletonLineView(widthFraction: 0.6)
                    ForEach(0..<6, id: \.self) { _ in
                        BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
                    }
                }
                .padding(.horizontal, BatSpacing.lg)
            }
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        }
    }
}

/// The Fixtures page while it loads: a few Fixture cards.
struct FixturesPageSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(spacing: BatSpacing.sm) {
                ForEach(0..<5, id: \.self) { _ in
                    BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget * 1.5)
                }
            }
        }
    }
}

/// The Player ranking page while it loads: a few ranked rows.
struct PlayerRankingPageSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(spacing: BatSpacing.sm) {
                ForEach(0..<7, id: \.self) { _ in
                    BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
                }
            }
        }
    }
}

#Preview("Screen") {
    BatPreviewMatrix {
        LeagueDetailSkeletonView(loadingLabel: "Loading League")
    }
}

#Preview("Pages") {
    BatPreviewMatrix {
        VStack(spacing: BatSpacing.lg) {
            FixturesPageSkeletonView(loadingLabel: "Loading Fixtures")
            PlayerRankingPageSkeletonView(loadingLabel: "Loading Player ranking")
        }
    }
}
