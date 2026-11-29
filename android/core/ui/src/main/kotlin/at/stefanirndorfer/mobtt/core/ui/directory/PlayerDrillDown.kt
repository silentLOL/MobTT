package at.stefanirndorfer.mobtt.core.ui.directory

import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryEntryUi
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryLoadFailure
import at.stefanirndorfer.mobtt.core.ui.directory.models.PlayerPath
import at.stefanirndorfer.mobtt.core.ui.directory.models.PlayerStep
import at.stefanirndorfer.mobtt.core.ui.directory.models.toLoadFailure
import at.stefanirndorfer.mobtt.domain.club.DataUnavailable
import at.stefanirndorfer.mobtt.domain.club.ListAssociationsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListLeaguesUseCase
import at.stefanirndorfer.mobtt.domain.user.ListLeaguePlayersUseCase
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map

/**
 * Lists what the user can pick at each [PlayerStep]. XTTV cannot search Players by name, so a Player is found
 * through their Association and League. Callers load a step once when the path changes and filter it locally
 * with [filteredBy], because the Players of a League are read from XTTV uncached.
 */
class PlayerDrillDown(
    private val listAssociations: ListAssociationsUseCase,
    private val listLeagues: ListLeaguesUseCase,
    private val listLeaguePlayers: ListLeaguePlayersUseCase,
    private val onFailure: (DirectoryLoadFailure) -> Unit = {},
) {
    /**
     * An unreachable XTTV reads as an empty step rather than an error, and is reported through [onFailure]. The Players step emits again as Club names
     * resolve, so the list shows before they do.
     */
    fun load(path: PlayerPath): Flow<List<DirectoryEntryUi>> = when (path.step) {
        PlayerStep.ASSOCIATION -> flow {
            emit(listAssociations().map { DirectoryEntryUi(it.id, it.name, subtitle = null, selected = false) })
        }
        PlayerStep.LEAGUE -> flow {
            emit(listLeagues(path.association!!.id).map { DirectoryEntryUi(it.id, it.name, subtitle = null, selected = false) })
        }
        PlayerStep.PLAYER -> listLeaguePlayers.stream(path.league!!.id).map { results ->
            results.map { DirectoryEntryUi(it.player.id, it.player.name, it.clubName, selected = false) }
        }
    }.catch { e ->
        if (e is DataUnavailable) {
            onFailure(e.toLoadFailure())
            emit(emptyList())
        } else {
            throw e
        }
    }
}

/** Keeps the entries whose title or subtitle contains [query], ignoring case. A blank query keeps all. */
fun List<DirectoryEntryUi>.filteredBy(query: String): List<DirectoryEntryUi> {
    val trimmed = query.trim()
    if (trimmed.isEmpty()) {
        return this
    }
    return filter { it.title.contains(trimmed, ignoreCase = true) || it.subtitle?.contains(trimmed, ignoreCase = true) == true }
}
