import SwiftUI

/// Shows one "no matches" message when every section is empty, so a search that found nothing says so.
/// With [scrollsList] the search field stays put and only the hits scroll; the view then fills the height it is offered.
struct DirectoryPickerView: View {
    let query: String
    let onQueryChange: (String) -> Void
    let sections: [DirectorySectionUi]
    let onEntryClick: (_ sectionIndex: Int, _ entry: DirectoryEntryUi) -> Void
    var placeholder: String = String(localized: "core_search_placeholder")
    var scrollsList = false
    /// Set when the list is empty because it could not load, so "no matches" is not shown.
    var failure: DirectoryLoadFailure?

    var body: some View {
        VStack(alignment: .leading, spacing: BatSpacing.md) {
            BatTextFieldView(
                text: Binding(get: { query }, set: onQueryChange),
                label: String(localized: "core_search_label"),
                placeholder: placeholder,
                leadingIcon: .search
            )
            if scrollsList {
                ScrollView {
                    list
                }
                .scrollBounceBehavior(.basedOnSize)
            } else {
                list
            }
        }
    }

    private var emptyMessage: LocalizedStringResource {
        switch failure {
        case .noConnection: "core_snackbar_no_connection"
        case .unavailable: "core_directory_unavailable_body"
        case nil: "core_search_empty_body"
        }
    }

    @ViewBuilder
    private var list: some View {
        VStack(alignment: .leading, spacing: BatSpacing.md) {
            if sections.allSatisfy({ $0.entries.isEmpty }) {
                Text(emptyMessage)
                    .batTextStyle(BatTypography.body)
                    .foregroundStyle(BatColor.textSecondary)
                    .onAppear { if failure != nil { AccessibilityNotification.Announcement(String(localized: emptyMessage)).post() } }
            }
            ForEach(Array(sections.enumerated()), id: \.offset) { sectionIndex, section in
                if !section.entries.isEmpty {
                    VStack(alignment: .leading, spacing: 0) {
                        if let title = section.title {
                            BatSectionHeaderView(title: title)
                        }
                        ForEach(section.entries) { entry in
                            BatSelectableRowView(
                                label: entry.title,
                                isSelected: entry.selected,
                                supportingText: entry.subtitle
                            ) {
                                onEntryClick(sectionIndex, entry)
                            }
                        }
                    }
                }
            }
        }
        .frame(maxWidth: .infinity, alignment: .leading)
    }
}

private let previewSections = [
    DirectorySectionUi(title: "Players", entries: [
        DirectoryEntryUi(id: "1", title: "Michael Huber", subtitle: "TTC Olympic", selected: true),
        DirectoryEntryUi(
            id: "2",
            title: "Katharina Habsburg-Lothringen-Esterházy",
            subtitle: "Union Tischtennisclub St. Pölten Nord-West",
            selected: false
        ),
    ]),
]

#Preview("Loaded") {
    BatPreviewMatrix {
        DirectoryPickerView(query: "", onQueryChange: { _ in }, sections: previewSections, onEntryClick: { _, _ in })
    }
}

#Preview("No matches") {
    BatPreviewMatrix {
        DirectoryPickerView(
            query: "zzz",
            onQueryChange: { _ in },
            sections: [DirectorySectionUi(title: nil, entries: [])],
            onEntryClick: { _, _ in }
        )
    }
}

#Preview("No connection") {
    BatPreviewMatrix {
        DirectoryPickerView(
            query: "",
            onQueryChange: { _ in },
            sections: [DirectorySectionUi(title: nil, entries: [])],
            onEntryClick: { _, _ in },
            failure: .noConnection
        )
    }
}

#Preview("Unavailable") {
    BatPreviewMatrix {
        DirectoryPickerView(
            query: "",
            onQueryChange: { _ in },
            sections: [DirectorySectionUi(title: nil, entries: [])],
            onEntryClick: { _, _ in },
            failure: .unavailable
        )
    }
}

