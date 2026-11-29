import SwiftUI

/// The Player screen before the Player is known: the name, the stat row and one section, shaped like the loaded screen.
struct PlayerDetailSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                BatSkeletonBlockView().frame(height: BatSizing.iconButton).frame(maxWidth: .infinity, alignment: .leading)
                HStack(spacing: BatSpacing.lg) {
                    BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget * 1.5)
                    BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget * 1.5)
                }
                BatSkeletonLineView(widthFraction: 0.3)
                BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
            }
            .padding(BatSpacing.lg)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        }
    }
}

/// The Club row, while the Club section loads.
struct ClubSectionSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
        }
    }
}

/// Two Team rows, while the Teams section loads.
struct TeamsSectionSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(spacing: BatSpacing.sm) {
                BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
                BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
            }
        }
    }
}

/// The chart, while the Rating history loads.
struct RatingHistorySkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            BatSkeletonBlockView().frame(height: BatSizing.chartHeight)
        }
    }
}

#Preview("Screen") {
    BatPreviewMatrix {
        PlayerDetailSkeletonView(loadingLabel: "Loading")
    }
}

#Preview("Sections") {
    BatPreviewMatrix {
        VStack(spacing: BatSpacing.lg) {
            ClubSectionSkeletonView(loadingLabel: "Loading")
            TeamsSectionSkeletonView(loadingLabel: "Loading")
            RatingHistorySkeletonView(loadingLabel: "Loading")
        }
    }
}
