package at.stefanirndorfer.mobtt.feature.club.impl.presentation.leaguedetail.models

import at.stefanirndorfer.mobtt.core.ui.section.SectionUi
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.domain.club.LeagueDetail
import at.stefanirndorfer.mobtt.domain.user.PlayerRankingRow

sealed interface LeagueDetailUiState {
    data object Loading : LeagueDetailUiState

    data object Error : LeagueDetailUiState

    /**
     * [highlightTeamId] is the Team marked in the table and the Fixtures, if any. Only then can the Fixtures be
     * narrowed to that Team with [onlyTeamFixtures]. [openedFromTeamId] is the Team whose screen the user came from;
     * its row does not open it again. [myPlayerId] marks My Player in the [ranking]. [selectedTab] is the page shown.
     * [fixtures] and [ranking] load the first time their tab is selected. [chosenFixtureList] is the list the user
     * picked on the Fixtures page, if any. [shareEnabled] is whether sharing the table is switched on. [isRefreshing] is
     * whether the user's pull to refresh is running: the content stays and only the native spinner shows.
     */
    data class Content(
        val detail: LeagueDetail,
        val highlightTeamId: String? = null,
        val onlyTeamFixtures: Boolean = false,
        val openedFromTeamId: String? = highlightTeamId,
        val fixtures: SectionUi<List<Fixture>> = SectionUi.Loading,
        val ranking: SectionUi<List<PlayerRankingRow>> = SectionUi.Loading,
        val selectedTab: LeagueDetailTab = LeagueDetailTab.Standings,
        val myPlayerId: String? = null,
        val chosenFixtureList: LeagueFixtureList? = null,
        val shareEnabled: Boolean = false,
        val isRefreshing: Boolean = false,
    ) : LeagueDetailUiState {
        /** Sharing is on and there is a table to share: not while loading, failed, or with no Team in the table. */
        val canShare: Boolean
            get() = shareEnabled && detail.standings.isNotEmpty()

        fun isMyPlayer(playerId: String): Boolean = playerId == myPlayerId

        /**
         * A Team highlighted without coming from its own screen is one of My Teams: only the League tab opens a League
         * that way. It is then called "my Team" rather than "this Team".
         */
        val highlightIsMyTeam: Boolean
            get() = highlightTeamId != null && openedFromTeamId == null

        fun isThisTeam(teamId: String): Boolean = teamId == highlightTeamId

        fun opensTeam(teamId: String): Boolean = teamId != openedFromTeamId

        fun isTeamFixture(fixture: Fixture): Boolean = isThisTeam(fixture.homeTeamId) || isThisTeam(fixture.awayTeamId)

        /**
         * The list shown: the user's choice, else Upcoming. With no upcoming Fixture but some played, Played, so the
         * page is not empty at the end of a season.
         */
        val shownFixtureList: LeagueFixtureList
            get() {
                chosenFixtureList?.let { return it }
                val someUpcoming = loadedFixtures.any { it.status !is FixtureStatus.Finished }
                return if (!someUpcoming && hasFixtures) {
                    LeagueFixtureList.Played
                } else {
                    LeagueFixtureList.Upcoming
                }
            }

        private val loadedFixtures: List<Fixture>
            get() = (fixtures as? SectionUi.Loaded)?.value.orEmpty()

        /** False when the League has no Fixture at all, or they are not loaded yet. */
        val hasFixtures: Boolean
            get() = loadedFixtures.isNotEmpty()

        /** The shown list, soonest first when upcoming and latest first when played. Empty until the Fixtures are loaded. */
        val visibleFixtures: List<Fixture>
            get() {
                val (played, upcoming) = loadedFixtures.partition { it.status is FixtureStatus.Finished }
                val shown = when (shownFixtureList) {
                    LeagueFixtureList.Upcoming -> upcoming.sortedBy { it.startsAt }
                    LeagueFixtureList.Played -> played.sortedByDescending { it.startsAt }
                }
                return if (onlyTeamFixtures) {
                    shown.filter(::isTeamFixture)
                } else {
                    shown
                }
            }
    }
}
