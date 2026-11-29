import SwiftUI

/// A section's own loading and failure; `content` draws the loaded value. While loading it shows `skeleton`, by default a
/// few generic lines; pass one shaped like the section for a closer match. With `onRetry`, an unavailable section offers
/// a retry that reloads only this section.
struct SectionStateView<Value: Equatable, Content: View, Skeleton: View>: View {
    let section: SectionUiState<Value>
    let loadingLabel: String
    let unavailableText: String
    var onRetry: (() -> Void)?
    let skeleton: Skeleton
    let content: (Value) -> Content

    init(
        section: SectionUiState<Value>,
        loadingLabel: String,
        unavailableText: String,
        onRetry: (() -> Void)? = nil,
        @ViewBuilder skeleton: () -> Skeleton,
        @ViewBuilder content: @escaping (Value) -> Content
    ) {
        self.section = section
        self.loadingLabel = loadingLabel
        self.unavailableText = unavailableText
        self.onRetry = onRetry
        self.skeleton = skeleton()
        self.content = content
    }

    var body: some View {
        switch section {
        case .loading:
            skeleton
        case .unavailable:
            VStack(alignment: .leading, spacing: BatSpacing.sm) {
                Text(unavailableText)
                    .batTextStyle(BatTypography.body)
                    .foregroundStyle(BatColor.textSecondary)
                    .onAppear { AccessibilityNotification.Announcement(unavailableText).post() }
                if let onRetry {
                    BatSecondaryButtonView(title: String(localized: "core_section_retry_button"), action: onRetry)
                }
            }
        case .loaded(let value):
            VStack(alignment: .leading, spacing: 0) { content(value) }
        }
    }
}

extension SectionStateView where Skeleton == SectionSkeletonView {
    init(
        section: SectionUiState<Value>,
        loadingLabel: String,
        unavailableText: String,
        onRetry: (() -> Void)? = nil,
        @ViewBuilder content: @escaping (Value) -> Content
    ) {
        self.init(
            section: section,
            loadingLabel: loadingLabel,
            unavailableText: unavailableText,
            onRetry: onRetry,
            skeleton: { SectionSkeletonView(loadingLabel: loadingLabel) },
            content: content
        )
    }
}

/// The skeleton a section shows when it does not bring its own: three lines, the last one shorter.
struct SectionSkeletonView: View {
    let loadingLabel: String

    var body: some View {
        BatSkeletonView(loadingLabel: loadingLabel) {
            VStack(alignment: .leading, spacing: BatSpacing.sm) {
                BatSkeletonLineView()
                BatSkeletonLineView()
                BatSkeletonLineView(widthFraction: 0.6)
            }
        }
    }
}

#Preview("Loading") {
    BatPreviewMatrix {
        SectionSkeletonView(loadingLabel: "Loading")
    }
}

#Preview {
    BatPreviewMatrix {
        VStack(spacing: BatSpacing.md) {
            SectionStateView(section: SectionUiState<String>.loading, loadingLabel: "Loading", unavailableText: "Unavailable") { Text($0) }
            SectionStateView(section: SectionUiState<String>.unavailable, loadingLabel: "Loading", unavailableText: "Can't load right now.") { Text($0) }
            SectionStateView(section: SectionUiState<String>.unavailable, loadingLabel: "Loading", unavailableText: "Can't load right now.", onRetry: {}) { Text($0) }
            SectionStateView(section: .loaded("Loaded content"), loadingLabel: "Loading", unavailableText: "Unavailable") { Text($0) }
        }
    }
}
