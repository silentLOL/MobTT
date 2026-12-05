import SwiftUI

/// The hero card's outline; also the hit shape of a card that is tappable as a whole.
func batHeroCardShape(attachedBelow: Bool) -> UnevenRoundedRectangle {
    UnevenRoundedRectangle(
        topLeadingRadius: 24,
        bottomLeadingRadius: attachedBelow ? 0 : 24,
        bottomTrailingRadius: attachedBelow ? 0 : 24,
        topTrailingRadius: 24,
        style: .continuous
    )
}

/// With `attachedBelow` the bottom corners are square, for a panel that continues the card directly beneath it.
struct BatHeroCardView<Content: View>: View {
    var attachedBelow = false
    @ViewBuilder let content: () -> Content

    private var shape: UnevenRoundedRectangle { batHeroCardShape(attachedBelow: attachedBelow) }

    var body: some View {
        VStack(alignment: .leading, spacing: 0) { content() }
            .padding(BatSpacing.xxl)
            .frame(maxWidth: .infinity, alignment: .leading)
            .background(BatGradient.hero, in: shape)
            .batShadow(.xl, tint: BatColor.heroStart)
    }
}

struct BatHeroPillView: View {
    let text: String

    var body: some View {
        Text(text)
            .textCase(.uppercase)
            .batTextStyle(BatTypography.overline)
            .foregroundStyle(BatColor.onHero)
            .padding(.horizontal, BatSpacing.md)
            .padding(.vertical, BatSpacing.xs)
            .background(BatColor.onHero.opacity(0.2), in: BatShapes.full)
    }
}

/// The pill on a row as tall as a touch target, so a trailing action overlaid at the top end never covers the text below.
/// A `trailing` action sits at the row's end instead, for a card whose content below is not combined for accessibility.
struct BatHeroPillRowView<Trailing: View>: View {
    let text: String
    @ViewBuilder let trailing: () -> Trailing

    var body: some View {
        HStack(spacing: 0) {
            BatHeroPillView(text: text)
            Spacer(minLength: 0)
            trailing()
        }
        .frame(minHeight: BatSizing.minTouchTarget)
    }
}

extension BatHeroPillRowView where Trailing == EmptyView {
    init(text: String) {
        self.init(text: text) { EmptyView() }
    }
}

struct BatHeroStatRowView<Content: View>: View {
    @ViewBuilder let content: () -> Content

    var body: some View {
        VStack(spacing: BatSpacing.lg) {
            Divider().overlay(BatColor.onHero.opacity(0.15))
            HStack(alignment: .top, spacing: BatSpacing.md) { content() }
        }
        .padding(.top, BatSpacing.lg)
    }
}

#Preview {
    BatPreviewMatrix {
        BatHeroCardView {
            BatHeroPillView(text: "Active player")
            Text("Michael Huber")
                .batTextStyle(BatTypography.display)
                .foregroundStyle(BatColor.onHero)
                .padding(.top, BatSpacing.sm)
            Text("TTC Olympic • WTTV")
                .batTextStyle(BatTypography.body)
                .foregroundStyle(BatColor.onHeroMuted)
            BatHeroStatRowView {
                BatStatView(label: "QTTR points", value: "1842", onHero: true)
                BatStatView(label: "ÖTTV rank", value: "#45", onHero: true)
                BatStatView(label: "Singles", value: "34:12", onHero: true)
            }
        }
    }
}

#Preview("Trailing action") {
    BatPreviewMatrix {
        BatHeroCardView {
            BatHeroPillRowView(text: "Fixture") {
                BatIconButtonView(icon: .share, accessibilityText: "Share Fixture") {}
            }
            Text("6 : 4")
                .batTextStyle(BatTypography.display)
                .foregroundStyle(BatColor.onHero)
        }
    }
}
