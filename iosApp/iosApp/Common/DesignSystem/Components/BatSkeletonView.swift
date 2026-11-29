import SwiftUI

/// The placeholder for something that is loading: put `BatSkeletonLineView`, `BatSkeletonBlockView` and
/// `BatSkeletonCircleView` in `content`, shaped like what will replace them. All of them shimmer in step. VoiceOver
/// finds one element, `loadingLabel`, and none of the shapes inside. With Reduce Motion on the shapes stay still.
struct BatSkeletonView<Content: View>: View {
    let loadingLabel: String
    @ViewBuilder let content: () -> Content

    var body: some View {
        content()
            .accessibilityElement(children: .ignore)
            .accessibilityLabel(Text(loadingLabel))
    }
}

/// A line of text that is still loading. Give it the width the text will have; its height is fixed (`skeletonLine`) and does not follow the text size.
struct BatSkeletonLineView: View {
    var widthFraction: CGFloat = 1

    var body: some View {
        FractionalWidthLayout(fraction: widthFraction) {
            BatSkeletonBlockView(shape: BatShapes.small)
        }
        .frame(height: BatSizing.skeletonLine)
    }
}

/// Gives its one child a fraction of the width it is offered, flush left.
private struct FractionalWidthLayout: Layout {
    let fraction: CGFloat

    func sizeThatFits(proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) -> CGSize {
        let offered = proposal.replacingUnspecifiedDimensions().width
        let height = subviews.first?.sizeThatFits(ProposedViewSize(width: offered * fraction, height: proposal.height)).height ?? 0
        return CGSize(width: offered, height: height)
    }

    func placeSubviews(in bounds: CGRect, proposal: ProposedViewSize, subviews: Subviews, cache: inout ()) {
        subviews.first?.place(at: bounds.origin, proposal: ProposedViewSize(width: bounds.width * fraction, height: bounds.height))
    }
}

/// A rectangle that is still loading, such as a card or an image; the caller sets its size.
struct BatSkeletonBlockView<S: Shape>: View {
    let shape: S

    var body: some View {
        shape.fill(BatColor.border).modifier(BatShimmer(shape: shape))
    }
}

extension BatSkeletonBlockView where S == RoundedRectangle {
    init() { self.init(shape: BatShapes.medium) }
}

/// A round picture that is still loading, such as an avatar.
struct BatSkeletonCircleView: View {
    let size: CGFloat

    var body: some View {
        BatSkeletonBlockView(shape: Circle()).frame(width: size, height: size)
    }
}

/// A soft band of light, as wide as the view, sweeping from just left of it to just right of it, repeating. Off with Reduce Motion.
private struct BatShimmer<S: Shape>: ViewModifier {
    let shape: S
    @Environment(\.accessibilityReduceMotion) private var reduceMotion
    @State private var swept = false

    func body(content: Content) -> some View {
        content
            .overlay {
                if !reduceMotion {
                    GeometryReader { proxy in
                        LinearGradient(
                            colors: [.clear, BatColor.surface.opacity(0.6), .clear],
                            startPoint: .leading,
                            endPoint: .trailing
                        )
                        .frame(width: proxy.size.width)
                        .offset(x: swept ? proxy.size.width : -proxy.size.width)
                    }
                    .clipShape(shape)
                }
            }
            .onAppear {
                guard !reduceMotion else { return }
                withAnimation(.linear(duration: 1.2).repeatForever(autoreverses: false)) { swept = true }
            }
    }
}

#Preview("Card") {
    BatPreviewMatrix {
        BatSkeletonView(loadingLabel: "Loading") {
            HStack(spacing: BatSpacing.md) {
                BatSkeletonCircleView(size: BatSizing.avatarSmall)
                VStack(alignment: .leading, spacing: BatSpacing.sm) {
                    BatSkeletonLineView(widthFraction: 0.6)
                    BatSkeletonLineView()
                }
            }
        }
    }
}

#Preview("Block") {
    BatPreviewMatrix {
        BatSkeletonView(loadingLabel: "Loading") {
            VStack(alignment: .leading, spacing: BatSpacing.md) {
                BatSkeletonBlockView().frame(height: BatSizing.chartHeight)
                BatSkeletonLineView(widthFraction: 0.4)
            }
        }
    }
}
