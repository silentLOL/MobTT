package at.stefanirndorfer.mobtt.domain.user

import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.club.TeamRepository
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Favorites that can no longer be resolved are left out. A [forceRefresh] asks XTTV again for the Clubs and Teams and
 * throws when that fails; Players come from the device and the Association from the cached directory.
 */
class ObserveResolvedFavoritesUseCase(
    private val favoritesRepository: FavoritesRepository,
    private val playerRepository: PlayerRepository,
    private val clubRepository: ClubRepository,
    private val associationRepository: AssociationRepository,
    private val teamRepository: TeamRepository,
) {
    operator fun invoke(forceRefresh: Boolean = false): Flow<List<ResolvedFavorite>> = favoritesRepository.observeFavorites().map { favorites ->
        favorites.mapNotNull { resolve(it, forceRefresh) }
    }

    private suspend fun resolve(favorite: Favorite, forceRefresh: Boolean): ResolvedFavorite? = when (favorite) {
        is Favorite.Player -> playerRepository.getPlayer(favorite.id)?.let { player ->
            ResolvedFavorite(favorite, player.name, clubRepository.getClub(player.clubId, forceRefresh)?.name)
        }
        is Favorite.Club -> clubRepository.getClub(favorite.id, forceRefresh)?.let { club ->
            ResolvedFavorite(favorite, club.name, associationRepository.getAssociation(club.associationId)?.code)
        }
        is Favorite.Team -> teamRepository.getTeam(favorite.id, forceRefresh)?.let { team ->
            ResolvedFavorite(favorite, team.name, clubRepository.getClub(team.clubId, forceRefresh)?.name)
        }
    }
}
