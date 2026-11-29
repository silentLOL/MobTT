import SwiftUI

/// The League tab while it finds My Player's League: the hero card and the standings, shaped like the loaded screen.
struct LeagueTabSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                BatSkeletonBlockView().frame(height: BatSizing.chartHeight / 2)
                BatSkeletonLineView(widthFraction: 0.4)
                VStack(spacing: BatSpacing.sm) {
                    ForEach(0..<6, id: \.self) { _ in
                        BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
                    }
                }
            }
            .padding(BatSpacing.lg)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        }
    }
}

#Preview {
    BatPreviewMatrix {
        LeagueTabSkeletonView(loadingLabel: "Finding your League")
    }
}
