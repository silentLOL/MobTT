import SwiftUI

/// The Club screen while it loads: the hero card, the Teams title and a few Team rows, shaped like the loaded screen.
struct ClubSkeletonView: View {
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
        ClubSkeletonView(loadingLabel: "Loading Club")
    }
}
