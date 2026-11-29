import Foundation

enum PlayerDetailAction {
    case favoriteClicked
    case clubClicked
    case teamClicked(id: String)
    case clubRetryClicked
    case teamsRetryClicked
    case ratingHistoryRetryClicked
    case ratingHistorySpanChosen(RatingHistorySpan)
    case ratingHistoryShareClicked
    case ratingInfoClicked
    case ratingInfoDismissed
    case ratingInfoLinkClicked
}

enum PlayerDetailEvent: Equatable {
    case openClub(clubId: String)
    case openTeam(teamId: String)
    /// Opened in the in-app browser.
    case openWebPage(url: URL)
    /// Opens the share sheet with the Rating history on screen as a picture and a short text.
    case shareRatingHistory(RatingHistoryShare)
}
