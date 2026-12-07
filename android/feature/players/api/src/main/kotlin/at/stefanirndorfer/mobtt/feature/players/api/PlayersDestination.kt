package at.stefanirndorfer.mobtt.feature.players.api

import at.stefanirndorfer.mobtt.feature.navigation.GlobalAppDestination
import at.stefanirndorfer.mobtt.feature.navigation.GlobalNavigator
import kotlinx.serialization.Serializable

@Serializable
data object PlayersDestination : GlobalAppDestination

/** A specific Player pushed on top of the current tab, e.g. from a Favorite. */
@Serializable
data class PlayerDetailDestination(val playerId: String) : GlobalAppDestination

/**
 * The Players search where tapping a Player makes them My Player; pushed from Home's choose prompt and from Settings.
 * [fromSettings] only tells analytics where the choice was made.
 */
@Serializable
data class ChoosePlayerDestination(val fromSettings: Boolean = false) : GlobalAppDestination

/** The same Players search where tapping a Player adds them as a Favorite; pushed from Home's add Favorite button. */
@Serializable
data object ChooseFavoriteDestination : GlobalAppDestination

fun GlobalNavigator.navigateToPlayers() = navigateTopLevel(PlayersDestination)

fun GlobalNavigator.navigateToPlayerDetail(playerId: String) = navigate(PlayerDetailDestination(playerId))

/** A Player opened from a Player link: on top of the start destination, whatever was open before. */
fun GlobalNavigator.navigateToPlayerFromLink(playerId: String) = navigateFromStart(PlayerDetailDestination(playerId))

fun GlobalNavigator.navigateToChoosePlayer(fromSettings: Boolean = false) = navigate(ChoosePlayerDestination(fromSettings))

fun GlobalNavigator.navigateToChooseFavorite() = navigate(ChooseFavoriteDestination)
