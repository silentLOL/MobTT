package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models

import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryEntryUi
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryLoadFailure
import at.stefanirndorfer.mobtt.core.ui.directory.models.PlayerStep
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

/**
 * Entries are marked selected when they are already a Favorite. While [step] is null the picker lists [clubs];
 * otherwise it is in the Player drill-down at [step], listing its [entries] (Associations, Leagues or Players)
 * under the names chosen so far in [breadcrumb].
 */
data class FavoritePickerUi(
    val query: String,
    val clubs: List<DirectoryEntryUi>,
    val step: PlayerStep? = null,
    val breadcrumb: String? = null,
    val entries: List<DirectoryEntryUi> = emptyList(),
    /** Set when the list could not load, so an empty list is not read as "no matches". */
    val failure: DirectoryLoadFailure? = null,
)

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
    val picker: FavoritePickerUi? = null,
    /** Whether the user's pull to refresh is running: the content stays and only the native spinner shows. */
    val isRefreshing: Boolean = false,
) {
    /** A card with no entry shows no line. */
    fun lineOf(card: Favorite): NextFixtureLineUi = nextFixtures[card] ?: NextFixtureLineUi.Hidden
}
