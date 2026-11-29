import SwiftUI

/// What a snackbar says about itself: `error` for something that went wrong, `info` for everything else.
enum BatSnackbarVariant {
    case error
    case info
}

/// A short message that comes and goes by itself, with an optional action (such as "Try again").
struct BatSnackbarView: View {
    let message: String
    var variant: BatSnackbarVariant = .info
    var actionLabel: String?
    var onAction: () -> Void = {}

    var body: some View {
        HStack(spacing: BatSpacing.sm) {
            Text(message)
                .batTextStyle(BatTypography.captionStrong)
                .foregroundStyle(content)
                .frame(maxWidth: .infinity, alignment: .leading)
                .padding(.vertical, BatSpacing.sm)
            if let actionLabel {
                Button(action: onAction) {
                    Text(actionLabel)
                        .batTextStyle(BatTypography.captionStrong)
                        .foregroundStyle(content)
                        .padding(.horizontal, BatSpacing.md)
                        .frame(minWidth: BatSizing.minTouchTarget, minHeight: BatSizing.minTouchTarget)
                }
                .buttonStyle(.plain)
            }
        }
        .padding(.leading, BatSpacing.lg)
        .padding(.trailing, BatSpacing.xs)
        .padding(.vertical, BatSpacing.xs)
        .frame(minHeight: BatSizing.minTouchTarget)
        .background(container, in: BatShapes.large)
        .batShadow(.xl)
        .accessibilityElement(children: .contain)
        .onAppear { AccessibilityNotification.Announcement(message).post() }
    }

    private var container: Color {
        switch variant {
        case .error: BatColor.danger
        case .info: BatColor.toast
        }
    }

    private var content: Color {
        switch variant {
        case .error: BatColor.onDanger
        case .info: BatColor.onToast
        }
    }
}

#Preview("Error with action") {
    BatPreviewMatrix {
        BatSnackbarView(message: "No internet connection", variant: .error, actionLabel: "Try again")
    }
}

#Preview("Info") {
    BatPreviewMatrix {
        BatSnackbarView(message: "Settings saved")
    }
}

#Preview("Long message") {
    BatPreviewMatrix {
        BatSnackbarView(
            message: "Your favourite players were saved and will be synced the next time you are online",
            actionLabel: "Undo"
        )
    }
}
