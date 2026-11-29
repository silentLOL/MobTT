import SwiftUI

/// A few rows of a directory list (Associations, Clubs, Players), while it loads.
struct DirectoryListSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(spacing: BatSpacing.sm) {
                ForEach(0..<6, id: \.self) { _ in
                    BatSkeletonBlockView().frame(height: BatSizing.minTouchTarget)
                }
            }
        }
    }
}

#Preview {
    BatPreviewMatrix {
        DirectoryListSkeletonView(loadingLabel: "Loading")
    }
}
