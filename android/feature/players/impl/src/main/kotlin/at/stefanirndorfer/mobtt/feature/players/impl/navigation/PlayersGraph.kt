package at.stefanirndorfer.mobtt.feature.players.impl.navigation

import androidx.navigation3.runtime.EntryProviderScope
import androidx.navigation3.runtime.NavKey
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsSource
import at.stefanirndorfer.mobtt.feature.club.api.navigateToClubDetail
import at.stefanirndorfer.mobtt.feature.club.api.navigateToTeamDetail
import at.stefanirndorfer.mobtt.feature.navigation.GlobalNavigator
import at.stefanirndorfer.mobtt.feature.players.api.ChooseFavoriteDestination
import at.stefanirndorfer.mobtt.feature.players.api.ChoosePlayerDestination
import at.stefanirndorfer.mobtt.feature.players.api.PlayerDetailDestination
import at.stefanirndorfer.mobtt.feature.players.api.PlayersDestination
import at.stefanirndorfer.mobtt.feature.players.api.navigateToPlayerDetail
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.PlayerDetailRoute
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.PlayersRoute
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.players.models.PlayersMode

fun EntryProviderScope<NavKey>.playersGraph(navigator: GlobalNavigator) {
    entry<PlayersDestination> {
        PlayersRoute(onOpenPlayer = navigator::navigateToPlayerDetail)
    }
    entry<ChoosePlayerDestination> { destination ->
        PlayersRoute(
            onOpenPlayer = navigator::navigateToPlayerDetail,
            mode = PlayersMode.ChooseMine,
            source = if (destination.fromSettings) AnalyticsSource.SETTINGS else AnalyticsSource.HOME,
            onChosen = navigator::goBack,
        )
    }
    entry<ChooseFavoriteDestination> {
        PlayersRoute(
            onOpenPlayer = navigator::navigateToPlayerDetail,
            mode = PlayersMode.ChooseFavorite,
            source = AnalyticsSource.HOME,
            onChosen = navigator::goBack,
        )
    }
    entry<PlayerDetailDestination> { destination ->
        PlayerDetailRoute(
            playerId = destination.playerId,
            onOpenClub = navigator::navigateToClubDetail,
            onOpenTeam = navigator::navigateToTeamDetail,
        )
    }
}
