package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models

sealed interface LeagueDetailAction {
    data object RetryClicked : LeagueDetailAction

    data object RefreshRequested : LeagueDetailAction

    data object ShareClicked : LeagueDetailAction

    data class OnlyTeamFixturesToggled(val enabled: Boolean) : LeagueDetailAction

    data class TeamClicked(val teamId: String) : LeagueDetailAction

    data class FixtureInfoClicked(val fixtureId: String) : LeagueDetailAction

    data class PlayerClicked(val playerId: String) : LeagueDetailAction

    data class TabSelected(val tab: LeagueDetailTab) : LeagueDetailAction

    data class FixtureListSelected(val list: LeagueFixtureList) : LeagueDetailAction
}
