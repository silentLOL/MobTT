package at.stefanirndorfer.mobtt.feature.home.impl.presentation.home.models

import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryEntryUi
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryLoadFailure
import at.stefanirndorfer.mobtt.core.ui.directory.models.PlayerStep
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
    ) : HomeSelectionUi

    data class Club(
        val name: String,
        val associationName: String,
        val clubId: String,
    ) : HomeSelectionUi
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

data class HomeUiState(
    /** True until the Selection and Favorites have loaded for the first time. */
    val isLoading: Boolean = false,
    val selection: HomeSelectionUi = HomeSelectionUi.None,
    val favorites: List<ResolvedFavorite> = emptyList(),
    val picker: FavoritePickerUi? = null,
    /** Whether the user's pull to refresh is running: the content stays and only the native spinner shows. */
    val isRefreshing: Boolean = false,
)
