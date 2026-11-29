package at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturelink

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsStart
import at.stefanirndorfer.mobtt.core.analytics.AnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.NoOpAnalyticsTracker
import at.stefanirndorfer.mobtt.core.analytics.fixtureLinkOpened
import at.stefanirndorfer.mobtt.core.analytics.leagueLinkOpened
import at.stefanirndorfer.mobtt.core.analytics.playerLinkOpened
import at.stefanirndorfer.mobtt.core.analytics.teamLinkOpened
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturelink.models.FixtureLinkAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturelink.models.FixtureLinkEvent
import co.touchlab.kermit.Logger
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.launch

/** Turns a link the app was opened with into the Fixture, Player, League or Team it names; any other link is ignored. */
class FixtureLinkViewModel(
    private val fixtureLinks: FixtureLinks,
    private val analytics: AnalyticsTracker = NoOpAnalyticsTracker,
) : ViewModel() {
    private val eventChannel = Channel<FixtureLinkEvent>()
    val events: Flow<FixtureLinkEvent> = eventChannel.receiveAsFlow()

    fun onAction(action: FixtureLinkAction) {
        when (action) {
            is FixtureLinkAction.LinkReceived -> open(action.url, action.coldStart)
        }
    }

    private fun open(url: String, coldStart: Boolean) {
        val start = if (coldStart) {
            AnalyticsStart.COLD
        } else {
            AnalyticsStart.RUNNING
        }
        val opening = fixtureLinks.fixtureIdOf(url)?.let { id ->
            analytics.fixtureLinkOpened(start)
            FixtureLinkEvent.OpenFixture(id)
        } ?: fixtureLinks.playerIdOf(url)?.let { id ->
            analytics.playerLinkOpened(start)
            FixtureLinkEvent.OpenPlayer(id)
        } ?: fixtureLinks.leagueIdOf(url)?.let { id ->
            analytics.leagueLinkOpened(start)
            FixtureLinkEvent.OpenLeague(id)
        } ?: fixtureLinks.teamIdOf(url)?.let { id ->
            analytics.teamLinkOpened(start)
            FixtureLinkEvent.OpenTeam(id)
        }
        if (opening == null) {
            logger.w { "Ignoring a link that is not one the app opens" }
            return
        }
        logger.i { "Opening $opening from a link" }
        viewModelScope.launch { eventChannel.send(opening) }
    }

    private companion object {
        val logger = Logger.withTag("FixtureLinkViewModel")
    }
}
