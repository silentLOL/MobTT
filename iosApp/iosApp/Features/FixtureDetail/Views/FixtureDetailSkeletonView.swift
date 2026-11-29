import SwiftUI

/// The Fixture screen while it loads: the result card, the details and the Matches, shaped like the loaded screen.
struct FixtureDetailSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                BatSkeletonBlockView().frame(height: BatSizing.chartHeight / 2)
                BatSkeletonLineView(widthFraction: 0.5)
                BatSkeletonLineView(widthFraction: 0.7)
                VStack(spacing: BatSpacing.sm) {
                    ForEach(0..<4, id: \.self) { _ in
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
        FixtureDetailSkeletonView(loadingLabel: "Loading Fixture")
    }
}
