package at.stefanirndorfer.mobtt.domain.user

import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first

/** What Home shows: the hero and the Favorites listed under it, each card with its Next Fixture. */
data class HomeContent(val userContext: UserContext, val favorites: List<ResolvedFavorite>, val nextFixtures: List<HomeCardFixture>)

/**
 * A Refresh of Home (ADR-0016): reads the hero and the Favorites again from XTTV, bypassing the cache for the Clubs and
 * Teams they name, then the Next Fixture of every card with its Fixtures read again. Throws `NoConnection` or
 * `DataUnavailable` when any read fails, so the screen keeps what it shows and no card mixes fresh and stale lines.
 * The forced reads replace the cached entries, so the observing use cases read the fresh data afterwards.
 */
class RefreshHomeUseCase(
    private val observeUserContext: ObserveUserContextUseCase,
    private val observeHomeFavorites: ObserveHomeFavoritesUseCase,
    private val getHomeNextFixture: GetHomeNextFixtureUseCase,
) {
    suspend operator fun invoke(): HomeContent {
        val userContext = observeUserContext.current(forceRefresh = true)
        val favorites = observeHomeFavorites(forceRefresh = true).first()
        val cards = listOfNotNull(userContext.heroCard) + favorites.map { it.favorite }
        val nextFixtures = coroutineScope {
            cards.map { card -> async { HomeCardFixture(card, getHomeNextFixture(card, forceRefresh = true)) } }.awaitAll()
        }
        return HomeContent(userContext, favorites, nextFixtures)
    }
}

/** The card the hero shows: My Player is a Player card and My Club a Club card. */
val UserContext.heroCard: Favorite?
    get() = when (this) {
        UserContext.None -> null
        is UserContext.MyPlayer -> Favorite.Player(player.id)
        is UserContext.MyClub -> Favorite.Club(club.id)
    }
