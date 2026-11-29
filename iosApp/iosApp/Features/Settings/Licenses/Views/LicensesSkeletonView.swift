import SwiftUI

/// The licenses list while it loads (it is read from the app's own files, so it needs no connection).
struct LicensesSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(spacing: BatSpacing.sm) {
                ForEach(0..<7, id: \.self) { _ in
                    BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
                }
            }
            .padding(BatSpacing.lg)
            .frame(maxWidth: .infinity, maxHeight: .infinity, alignment: .top)
        }
    }
}

#Preview {
    BatPreviewMatrix {
        LicensesSkeletonView(loadingLabel: "Loading")
    }
}
