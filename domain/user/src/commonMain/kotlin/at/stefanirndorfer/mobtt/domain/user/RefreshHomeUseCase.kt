package at.stefanirndorfer.mobtt.domain.user

import kotlinx.coroutines.flow.first

/** What Home shows: the hero and the Favorites listed under it. */
data class HomeContent(val userContext: UserContext, val favorites: List<ResolvedFavorite>)

/**
 * A Refresh of Home (ADR-0016): reads the hero and the Favorites again from XTTV, bypassing the cache for the Clubs and
 * Teams they name. Throws `NoConnection` or `DataUnavailable` when a read fails, so the screen keeps what it shows.
 * The forced reads replace the cached entries, so the observing use cases read the fresh data afterwards.
 */
class RefreshHomeUseCase(
    private val observeUserContext: ObserveUserContextUseCase,
    private val observeHomeFavorites: ObserveHomeFavoritesUseCase,
) {
    suspend operator fun invoke(): HomeContent = HomeContent(
        userContext = observeUserContext.current(forceRefresh = true),
        favorites = observeHomeFavorites(forceRefresh = true).first(),
    )
}
