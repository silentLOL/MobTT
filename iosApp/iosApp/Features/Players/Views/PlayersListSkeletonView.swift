import SwiftUI

/// The search field and a few Player rows, while the Club's Players load.
struct PlayersListSkeletonView: View {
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

#Preview {
    BatPreviewMatrix {
        PlayersListSkeletonView(loadingLabel: "Loading")
    }
}
