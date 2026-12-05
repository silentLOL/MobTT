package at.stefanirndorfer.mobtt.domain.user

import at.stefanirndorfer.mobtt.domain.club.ClubRepository
import at.stefanirndorfer.mobtt.domain.club.FixtureRepository
import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.club.Team
import at.stefanirndorfer.mobtt.domain.club.TeamRepository
import at.stefanirndorfer.mobtt.domain.club.nextFixtureOf
import at.stefanirndorfer.mobtt.domain.player.PlayerRepository
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope

/**
 * The Next Fixture of one Home card, named by the [Favorite] it shows: My Player is a Player card and My Club a Club card.
 *  - A Team's is its own.
 *  - A Club's is the earliest across its Teams, with the name of the Team that plays it.
 *  - A Player's is their Club's, with the Club's name: XTTV links Players to Clubs, not Teams, until lineups exist.
 */
class GetHomeNextFixtureUseCase(
    private val playerRepository: PlayerRepository,
    private val clubRepository: ClubRepository,
    private val teamRepository: TeamRepository,
    private val fixtureRepository: FixtureRepository,
) {
    /**
     * Null when the Player, Club or Team can no longer be resolved. Throws `DataUnavailable` when XTTV cannot be reached.
     * A [forceRefresh] asks XTTV again for the Fixtures and throws when any read fails, never answering from the cache.
     * The Player, Club and Team themselves come from the cache; a Refresh of Home reads them again first.
     */
    suspend operator fun invoke(card: Favorite, forceRefresh: Boolean = false): HomeNextFixture? = when (card) {
        is Favorite.Team -> teamRepository.getTeam(card.id)?.let { HomeNextFixture(nextOf(it, forceRefresh), teamName = null, clubName = null) }
        is Favorite.Club -> clubRepository.getClub(card.id)?.let { earliestOf(card.id, forceRefresh) }
        is Favorite.Player -> playerRepository.getPlayer(card.id)?.let { player ->
            clubRepository.getClub(player.clubId)?.let { club -> earliestOf(club.id, forceRefresh).copy(clubName = club.name) }
        }
    }

    private suspend fun nextOf(team: Team, forceRefresh: Boolean): NextFixture = nextFixtureOf(team, fixtureRepository.getFixtures(team.id, forceRefresh))

    /** The earliest Next Fixture across the Club's Teams; a free week when none has one. */
    private suspend fun earliestOf(clubId: String, forceRefresh: Boolean): HomeNextFixture = coroutineScope {
        teamRepository.getTeams(clubId)
            .map { team -> async { team to nextOf(team, forceRefresh) } }
            .awaitAll()
            .mapNotNull { (team, next) -> (next as? NextFixture.Scheduled)?.let { team to it } }
            .minByOrNull { (_, next) -> next.fixture.startsAt }
            ?.let { (team, next) -> HomeNextFixture(next, teamName = team.name, clubName = null) }
            ?: HomeNextFixture(NextFixture.FreeWeek, teamName = null, clubName = null)
    }
}
