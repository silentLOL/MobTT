package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models

sealed interface TeamDetailEvent {
    data class OpenLeague(val leagueId: String, val teamId: String) : TeamDetailEvent

    data class OpenPlayer(val playerId: String) : TeamDetailEvent

    /** Opens the share sheet with the Team as a picture and a short text. */
    data class ShareTeam(val share: TeamShare, val link: String?) : TeamDetailEvent
}
