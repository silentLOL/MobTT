package at.stefanirndorfer.mobtt.domain.user

import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.AssociationRepository
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

/**
 * Emits [UserContext.None] when nothing is chosen or the chosen Player or Club
 * can no longer be resolved, so the user is asked to choose again. A [forceRefresh] asks XTTV again for the Club and
 * throws when that fails; the Association comes from the cached directory.
 */
class ObserveUserContextUseCase(
    private val selectionRepository: UserSelectionRepository,
    private val playerRepository: PlayerRepository,
    private val clubRepository: ClubRepository,
    private val associationRepository: AssociationRepository,
) {
    operator fun invoke(forceRefresh: Boolean = false): Flow<UserContext> = selectionRepository.observeSelection().map { selection ->
        resolve(selection, forceRefresh)
    }

    /** The Context of the current Selection, read once. */
    suspend fun current(forceRefresh: Boolean = false): UserContext = resolve(selectionRepository.observeSelection().first(), forceRefresh)

    private suspend fun resolve(selection: UserSelection, forceRefresh: Boolean): UserContext = when (selection) {
        UserSelection.None -> UserContext.None
        is UserSelection.MyPlayer -> resolvePlayer(selection.playerId, forceRefresh)
        is UserSelection.MyClub -> resolveMyClub(selection.clubId, forceRefresh)
    }

    private suspend fun resolvePlayer(playerId: String, forceRefresh: Boolean): UserContext {
        val player = playerRepository.getPlayer(playerId) ?: return UserContext.None
        val (club, association) = resolveClub(player.clubId, forceRefresh) ?: return UserContext.None
        return UserContext.MyPlayer(player, club, association)
    }

    private suspend fun resolveMyClub(clubId: String, forceRefresh: Boolean): UserContext {
        val (club, association) = resolveClub(clubId, forceRefresh) ?: return UserContext.None
        return UserContext.MyClub(club, association)
    }

    private suspend fun resolveClub(clubId: String, forceRefresh: Boolean): Pair<Club, Association>? {
        val club = clubRepository.getClub(clubId, forceRefresh) ?: return null
        val association = associationRepository.getAssociation(club.associationId) ?: return null
        return club to association
    }
}
