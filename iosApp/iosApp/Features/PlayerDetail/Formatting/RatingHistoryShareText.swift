import Foundation

extension RatingHistoryShare {
    /// The short text next to the Rating history picture: the Player and their current Rating with its Deviation. `locale` picks the language.
    func content(locale: Locale = .current) -> ShareContent {
        let text = ShareStrings(locale: locale)
        return ShareContent(
            subject: text("player_detail_rating_history_share_subject \(playerName)"),
            text: text("player_detail_rating_history_share_text \(playerName) \(points) \(deviation)").endingWith(link)
        )
    }
}
