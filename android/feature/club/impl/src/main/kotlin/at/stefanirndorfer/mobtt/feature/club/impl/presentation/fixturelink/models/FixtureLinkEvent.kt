package at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturelink.models

sealed interface FixtureLinkEvent {
    data class OpenFixture(val fixtureId: String) : FixtureLinkEvent

    data class OpenPlayer(val playerId: String) : FixtureLinkEvent

    data class OpenLeague(val leagueId: String) : FixtureLinkEvent

    data class OpenTeam(val teamId: String) : FixtureLinkEvent
}
