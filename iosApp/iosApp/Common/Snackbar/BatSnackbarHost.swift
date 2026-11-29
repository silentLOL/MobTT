import SwiftUI

private struct BatSnackbarHostModifier: ViewModifier {
    let controller: SnackbarController
    let bottomInset: CGFloat
    @Environment(\.accessibilityReduceMotion) private var reduceMotion

    func body(content: Content) -> some View {
        content.overlay(alignment: .bottom) {
            if let message = controller.current {
                BatSnackbarView(
                    message: message.text,
                    variant: message.variant,
                    actionLabel: message.actionLabel,
                    onAction: controller.performAction
                )
                .frame(maxWidth: BatSizing.maxContentWidth)
                .padding(.horizontal, BatSpacing.lg)
                .padding(.bottom, bottomInset)
                .transition(.move(edge: .bottom).combined(with: .opacity))
                .id(message.text)
            }
        }
        .animation(reduceMotion ? nil : .default, value: controller.current)
    }
}

extension View {
    /// Shows what `controller` is sent, one message at a time, above the bottom of the view. `bottomInset` clears a tab bar.
    func batSnackbarHost(controller: SnackbarController = .shared, bottomInset: CGFloat = 0) -> some View {
        modifier(BatSnackbarHostModifier(controller: controller, bottomInset: bottomInset))
    }
}
