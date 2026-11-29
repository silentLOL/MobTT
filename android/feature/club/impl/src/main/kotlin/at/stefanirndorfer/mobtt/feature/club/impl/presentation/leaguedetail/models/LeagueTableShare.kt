package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models

import at.stefanirndorfer.mobtt.domain.club.Standing
import kotlinx.datetime.LocalDate

/**
 * What is shared of a League's table: the whole table as the screen shows it, the Team it marks ([highlightTeamId], which
 * is "my Team" when [highlightIsMyTeam]), and the day it was [drawnOn].
 */
data class LeagueTableShare(
    val leagueName: String,
    val standings: List<Standing>,
    val highlightTeamId: String?,
    val highlightIsMyTeam: Boolean,
    val drawnOn: LocalDate,
)
