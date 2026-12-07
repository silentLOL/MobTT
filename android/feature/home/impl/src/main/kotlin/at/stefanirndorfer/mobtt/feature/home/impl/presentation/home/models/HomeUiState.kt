package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models

import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.HomeNextFixture
import at.stefanirndorfer.mobtt.domain.user.ResolvedFavorite

sealed interface HomeSelectionUi {
    data object None : HomeSelectionUi

    /** XTTV could not be reached to resolve the choice, so neither the prompt nor a name is shown. */
    data object Unavailable : HomeSelectionUi

    data class Player(
        val name: String,
        val clubName: String,
        val associationName: String,
        val playerId: String,
    ) : HomeSelectionUi {
        val card: Favorite get() = Favorite.Player(playerId)
    }

    data class Club(
        val name: String,
        val associationName: String,
        val clubId: String,
    ) : HomeSelectionUi {
        val card: Favorite get() = Favorite.Club(clubId)
    }
}

/** What a card's Next Fixture line shows: a skeleton while it loads, the Fixture, or nothing when it could not be read. */
sealed interface NextFixtureLineUi {
    data object Loading : NextFixtureLineUi

    data class Loaded(val value: HomeNextFixture) : NextFixtureLineUi

    data object Hidden : NextFixtureLineUi
}

data class HomeUiState(
    /** True until the Selection and Favorites have loaded for the first time. */
    val isLoading: Boolean = false,
    val selection: HomeSelectionUi = HomeSelectionUi.None,
    val favorites: List<ResolvedFavorite> = emptyList(),
    /** The line of every card on screen, keyed by the Favorite it names: My Player is a Player card and My Club a Club card. */
    val nextFixtures: Map<Favorite, NextFixtureLineUi> = emptyMap(),
    /** Whether the user's pull to refresh is running: the content stays and only the native spinner shows. */
    val isRefreshing: Boolean = false,
) {
    /** A card with no entry shows no line. */
    fun lineOf(card: Favorite): NextFixtureLineUi = nextFixtures[card] ?: NextFixtureLineUi.Hidden
}
