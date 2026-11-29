package at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.formatting

import android.content.Context
import at.stefanirndorfer.mobtt.core.localization.R
import at.stefanirndorfer.mobtt.core.ui.share.ShareContent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.teamdetail.models.TeamShare

/** The short text next to the Team picture: the Team with its Club, and its League when there is one. */
fun Context.teamShare(share: TeamShare): ShareContent {
    val league = share.leagueName
    return ShareContent(
        subject = getString(R.string.team_detail_share_subject, share.teamName),
        text = if (league == null) {
            getString(R.string.team_detail_share_text, share.teamName, share.clubName)
        } else {
            getString(R.string.team_detail_share_text_league, share.teamName, share.clubName, league)
        },
    )
}
