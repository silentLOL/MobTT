package at.stefanirndorfer.mobtt.feature.club.api

import at.stefanirndorfer.mobtt.feature.navigation.GlobalAppDestination
import at.stefanirndorfer.mobtt.feature.navigation.GlobalNavigator
import kotlinx.serialization.Serializable

/** The Club tab: shows the Club derived from My Player or My Club. */
@Serializable
data object ClubDestination : GlobalAppDestination

/** The League tab: the League of My Player's Team, or why there is none. */
@Serializable
data object LeagueTabDestination : GlobalAppDestination

/** A specific Club pushed on top of the current tab, e.g. from a Favorite. */
@Serializable
data class ClubDetailDestination(val clubId: String) : GlobalAppDestination

/**
 * The Association → Club search where choosing a Club makes it My Club; pushed from Home's choose prompt and from
 * Settings. [fromSettings] only tells analytics where the choice was made.
 */
@Serializable
data class ChooseClubDestination(val fromSettings: Boolean = false) : GlobalAppDestination

@Serializable
data class TeamDetailDestination(val teamId: String) : GlobalAppDestination

/**
 * [highlightTeamId] marks that Team in the table and the Fixtures. [openedFromTeamId] is the Team whose screen pushed
 * this League, so its row does not open it again.
 */
@Serializable
data class LeagueDetailDestination(
    val leagueId: String,
    val highlightTeamId: String? = null,
    val openedFromTeamId: String? = null,
) : GlobalAppDestination

/** A Fixture with its Matches, pushed from a Fixture row or opened from a Fixture link. */
@Serializable
data class FixtureDetailDestination(val fixtureId: String) : GlobalAppDestination

fun GlobalNavigator.navigateToClub() = navigateTopLevel(ClubDestination)

fun GlobalNavigator.navigateToClubDetail(clubId: String) = navigate(ClubDetailDestination(clubId))

fun GlobalNavigator.navigateToTeamDetail(teamId: String) = navigate(TeamDetailDestination(teamId))

fun GlobalNavigator.navigateToLeagueDetail(leagueId: String, highlightTeamId: String? = null) = navigate(LeagueDetailDestination(leagueId, highlightTeamId))

/** The League of [teamId], opened from that Team's screen: the Team is highlighted and its row is not a link. */
fun GlobalNavigator.navigateToLeagueDetailFromTeam(leagueId: String, teamId: String) = navigate(LeagueDetailDestination(leagueId, highlightTeamId = teamId, openedFromTeamId = teamId))

fun GlobalNavigator.navigateToChooseClub(fromSettings: Boolean = false) = navigate(ChooseClubDestination(fromSettings))

fun GlobalNavigator.navigateToFixtureDetail(fixtureId: String) = navigate(FixtureDetailDestination(fixtureId))

/** A Team opened from a Team link: on top of the start destination, whatever was open before. */
fun GlobalNavigator.navigateToTeamFromLink(teamId: String) = navigateFromStart(TeamDetailDestination(teamId))

/** A League opened from a League link: on top of the start destination, whatever was open before. */
fun GlobalNavigator.navigateToLeagueFromLink(leagueId: String) = navigateFromStart(LeagueDetailDestination(leagueId))

/** A Fixture opened from a Fixture link: on top of the start destination, whatever was open before. */
fun GlobalNavigator.navigateToFixtureFromLink(fixtureId: String) = navigateFromStart(FixtureDetailDestination(fixtureId))
