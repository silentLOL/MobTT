import SwiftUI

/// Home while My Player or My Club and the Favorites load: the hero card, the Favorites title and a few rows.
struct HomeSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                BatSkeletonBlockView().frame(height: BatSizing.chartHeight / 2)
                BatSkeletonLineView(widthFraction: 0.3)
                VStack(spacing: BatSpacing.sm) {
                    ForEach(0..<3, id: \.self) { _ in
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
        HomeSkeletonView(loadingLabel: "Loading")
    }
}
