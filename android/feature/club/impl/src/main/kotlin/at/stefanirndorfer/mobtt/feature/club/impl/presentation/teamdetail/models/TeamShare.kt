package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models

import at.stefanirndorfer.mobtt.domain.club.NextFixture
import at.stefanirndorfer.mobtt.domain.club.Standing

/**
 * What is shared of a Team: its name and Club, and the parts XTTV gives: its League, its place in the League's table
 * and its next Fixture ([nextFixture] is null in a free week). A part that is null is left out.
 */
data class TeamShare(
    val teamName: String,
    val clubName: String,
    val leagueName: String?,
    val standing: Standing?,
    val nextFixture: NextFixture.Scheduled?,
)
