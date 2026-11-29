package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models

sealed interface LeagueDetailEvent {
    data class OpenTeam(val teamId: String) : LeagueDetailEvent

    data class OpenFixture(val fixtureId: String) : LeagueDetailEvent

    data class OpenPlayer(val playerId: String) : LeagueDetailEvent

    /** Opens the share sheet with the League's table as a picture and a short text. */
    data class ShareLeagueTable(val share: LeagueTableShare, val link: String?) : LeagueDetailEvent
}
