import SwiftUI

/// A strip of text tabs, one per page of `options`; `selectedIndex` is the shown page. The tabs share the width while
/// they fit and scroll sideways when they do not (long labels, large Dynamic Type), so a label is never truncated.
struct BatTabRowView: View {
    let options: [String]
    let selectedIndex: Int
    let onSelect: (Int) -> Void

    var body: some View {
        ViewThatFits(in: .horizontal) {
            tabs(equalWidth: true)
            ScrollViewReader { proxy in
                ScrollView(.horizontal, showsIndicators: false) {
                    tabs(equalWidth: false)
                }
                .onChange(of: selectedIndex, initial: true) { _, index in
                    withAnimation { proxy.scrollTo(index, anchor: .center) }
                }
            }
        }
        .background(BatColor.surface)
        .overlay(alignment: .bottom) {
            Rectangle().fill(BatColor.border).frame(height: BatSizing.borderThin)
        }
    }

    private func tabs(equalWidth: Bool) -> some View {
        HStack(spacing: 0) {
            ForEach(Array(options.enumerated()), id: \.offset) { index, option in
                tab(option, isSelected: index == selectedIndex) { onSelect(index) }
                    .frame(maxWidth: equalWidth ? .infinity : nil)
                    .id(index)
            }
        }
    }

    private func tab(_ label: String, isSelected: Bool, action: @escaping () -> Void) -> some View {
        Button(action: action) {
            Text(label)
                .batTextStyle(BatTypography.bodyStrong)
                .foregroundStyle(isSelected ? BatColor.brand : BatColor.textSecondary)
                .lineLimit(1)
                .fixedSize(horizontal: true, vertical: false)
                .padding(.horizontal, BatSpacing.lg)
                .frame(maxWidth: .infinity, minHeight: BatSizing.minTouchTarget)
                .overlay(alignment: .bottom) {
                    Rectangle()
                        .fill(isSelected ? BatColor.brand : Color.clear)
                        .frame(height: BatSizing.borderFocused)
                }
                .contentShape(Rectangle())
        }
        .buttonStyle(.plain)
        .accessibilityAddTraits(isSelected ? .isSelected : [])
    }
}

#Preview {
    BatPreviewMatrix {
        VStack(spacing: BatSpacing.lg) {
            BatTabRowView(options: ["League table", "Fixtures", "Player ranking"], selectedIndex: 0, onSelect: { _ in })
            BatTabRowView(options: ["Clasamentul ligii", "Meciuri", "Clasamentul jucătorilor"], selectedIndex: 2, onSelect: { _ in })
        }
    }
}
