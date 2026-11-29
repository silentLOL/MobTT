import Foundation

extension LeagueTableShare {
    /// The short text next to the League table picture: the League and the day the table was drawn. `locale` picks the language.
    func content(locale: Locale = .current) -> ShareContent {
        let text = ShareStrings(locale: locale)
        return ShareContent(
            subject: text("league_detail_table_share_subject \(leagueName)"),
            text: text("league_detail_table_share_text \(leagueName) \(drawnOn.shareDayLabel(locale: locale))").endingWith(link)
        )
    }
}

extension Date {
    /// A day in the medium date style of `locale` (as on Android), in the device's time zone, e.g. "Nov 29, 2026" or "29.11.2026".
    func shareDayLabel(locale: Locale) -> String {
        let format = DateFormatter()
        format.locale = locale
        format.dateStyle = .medium
        format.timeStyle = .none
        return format.string(from: self)
    }
}
