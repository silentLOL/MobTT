import SwiftUI

/// The Team screen while it loads: the name, the League card and a lineup, shaped like the loaded screen.
struct TeamDetailSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(alignment: .leading, spacing: BatSpacing.lg) {
                BatSkeletonLineView(widthFraction: 0.6)
                BatSkeletonBlockView().frame(height: BatSizing.chartHeight / 2)
                BatSkeletonLineView(widthFraction: 0.3)
                VStack(spacing: BatSpacing.sm) {
                    ForEach(0..<5, id: \.self) { _ in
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
        TeamDetailSkeletonView(loadingLabel: "Loading Team")
    }
}
