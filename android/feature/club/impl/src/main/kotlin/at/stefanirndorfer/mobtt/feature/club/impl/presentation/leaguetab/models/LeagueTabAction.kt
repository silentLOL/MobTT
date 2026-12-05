package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguetab.models

sealed interface LeagueTabAction {
    data object RetryClicked : LeagueTabAction

    /** The user pulled the cards down to Refresh them. */
    data object RefreshRequested : LeagueTabAction

    data object ChoosePlayerClicked : LeagueTabAction

    data class MyPlayerClicked(val playerId: String) : LeagueTabAction

    data class TeamCardClicked(val leagueId: String, val teamId: String) : LeagueTabAction
}
