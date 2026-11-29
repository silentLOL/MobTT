import Foundation

extension TeamShare {
    /// The short text next to the Team picture: the Team, its Club and, when it has one, its League. `locale` picks the language.
    func content(locale: Locale = .current) -> ShareContent {
        let text = ShareStrings(locale: locale)
        return ShareContent(
            subject: text("team_detail_share_subject \(teamName)"),
            text: (leagueName.map { text("team_detail_share_text_league \(teamName) \(clubName) \($0)") }
                ?? text("team_detail_share_text \(teamName) \(clubName)")).endingWith(link)
        )
    }
}
