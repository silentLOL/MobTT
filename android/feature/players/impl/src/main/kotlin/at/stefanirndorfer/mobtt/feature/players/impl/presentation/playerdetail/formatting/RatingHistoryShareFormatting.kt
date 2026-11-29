package at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.formatting

import android.content.Context
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.share.ShareContent
import at.stefanirndorfer.mobtt.core.ui.share.endingWith
import at.stefanirndorfer.mobtt.feature.players.impl.presentation.playerdetail.models.RatingHistoryShare

/** The short text next to the Rating history picture: the Player and their current Rating with its Deviation, then the Player [link]. */
fun Context.ratingHistoryShare(share: RatingHistoryShare, link: String?): ShareContent = ShareContent(
    subject = getString(R.string.player_detail_rating_history_share_subject, share.playerName),
    text = getString(R.string.player_detail_rating_history_share_text, share.playerName, share.current.points, share.current.deviation).endingWith(link),
)
