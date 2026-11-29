package at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models

import at.stefanirndorfer.mobtt.domain.rating.Rating
import at.stefanirndorfer.mobtt.domain.rating.RatingUpdate

/** What is shared of a Rating history: the Player, their latest [current] Rating and the [updates] the chart on screen shows. */
data class RatingHistoryShare(val playerName: String, val current: Rating, val updates: List<RatingUpdate>)
