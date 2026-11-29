import Foundation

/// What is shared of a League table: the League, every row as the screen shows it (the marked Team's row has `isThisTeam`),
/// and the day it was drawn. `highlightIsMyTeam` picks "My Team" over "This Team" for the marked row's badge.
struct LeagueTableShare: Equatable {
    let leagueName: String
    let standings: [StandingRowUi]
    let highlightIsMyTeam: Bool
    let drawnOn: Date
    /// The League link (ADR-0011), nil while there is no links domain.
    var link: String?
}
