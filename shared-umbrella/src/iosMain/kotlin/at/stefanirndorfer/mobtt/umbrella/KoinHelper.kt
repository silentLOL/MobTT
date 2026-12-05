package at.stefanirndorfer.mobtt.umbrella

import at.stefanirndorfer.mobtt.core.di.initKoin
import at.stefanirndorfer.mobtt.core.fakedirectory.fakeDirectoryModule
import at.stefanirndorfer.mobtt.core.network.AppConfig
import at.stefanirndorfer.mobtt.core.network.Environment
import at.stefanirndorfer.mobtt.core.network.installLogWriters
import at.stefanirndorfer.mobtt.domain.app.GetPlatformNameUseCase
import at.stefanirndorfer.mobtt.domain.club.Association
import at.stefanirndorfer.mobtt.domain.club.Club
import at.stefanirndorfer.mobtt.domain.club.ClubOverview
import at.stefanirndorfer.mobtt.domain.club.ClubPlayers
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureDetail
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.domain.club.GetClubOverviewUseCase
import at.stefanirndorfer.mobtt.domain.club.GetFixtureDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.GetLeagueDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.GetLeagueFixturesUseCase
import at.stefanirndorfer.mobtt.domain.club.GetTeamDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.League
import at.stefanirndorfer.mobtt.domain.club.LeagueDetail
import at.stefanirndorfer.mobtt.domain.club.LeagueTableSharing
import at.stefanirndorfer.mobtt.domain.club.ListAssociationClubsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListAssociationsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListClubPlayersUseCase
import at.stefanirndorfer.mobtt.domain.club.ListLeaguesUseCase
import at.stefanirndorfer.mobtt.domain.club.NoConnectionReports
import at.stefanirndorfer.mobtt.domain.club.SearchClubsUseCase
import at.stefanirndorfer.mobtt.domain.club.TeamDetail
import at.stefanirndorfer.mobtt.domain.club.TeamSharing
import at.stefanirndorfer.mobtt.domain.player.Player
import at.stefanirndorfer.mobtt.domain.rating.GetRatingHistoryUseCase
import at.stefanirndorfer.mobtt.domain.rating.GetRatingsCentralIdUseCase
import at.stefanirndorfer.mobtt.domain.rating.RatingHistory
import at.stefanirndorfer.mobtt.domain.reviewprompt.RatingHistoryVisit
import at.stefanirndorfer.mobtt.domain.reviewprompt.RatingHistoryVisits
import at.stefanirndorfer.mobtt.domain.reviewprompt.RecordLaunchUseCase
import at.stefanirndorfer.mobtt.domain.reviewprompt.ReviewPromptRequests
import at.stefanirndorfer.mobtt.domain.user.AddFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.Favorite
import at.stefanirndorfer.mobtt.domain.user.GetHomeNextFixtureUseCase
import at.stefanirndorfer.mobtt.domain.user.GetPlayerClubUseCase
import at.stefanirndorfer.mobtt.domain.user.GetPlayerRankingUseCase
import at.stefanirndorfer.mobtt.domain.user.GetPlayerTeamsUseCase
import at.stefanirndorfer.mobtt.domain.user.GetPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.HomeContent
import at.stefanirndorfer.mobtt.domain.user.HomeNextFixture
import at.stefanirndorfer.mobtt.domain.user.ListLeaguePlayersUseCase
import at.stefanirndorfer.mobtt.domain.user.MyTeams
import at.stefanirndorfer.mobtt.domain.user.ObserveFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveHomeFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveMyTeamsUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveResolvedFavoritesUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUsageConsentPromptUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUsageConsentUseCase
import at.stefanirndorfer.mobtt.domain.user.ObserveUserContextUseCase
import at.stefanirndorfer.mobtt.domain.user.PlayerClub
import at.stefanirndorfer.mobtt.domain.user.PlayerRankingRow
import at.stefanirndorfer.mobtt.domain.user.PlayerSearchResult
import at.stefanirndorfer.mobtt.domain.user.PlayerTeams
import at.stefanirndorfer.mobtt.domain.user.RefreshHomeUseCase
import at.stefanirndorfer.mobtt.domain.user.RememberPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.RemoveFavoriteUseCase
import at.stefanirndorfer.mobtt.domain.user.ResolvedFavorite
import at.stefanirndorfer.mobtt.domain.user.SetMyClubUseCase
import at.stefanirndorfer.mobtt.domain.user.SetMyPlayerUseCase
import at.stefanirndorfer.mobtt.domain.user.SetUsageConsentUseCase
import at.stefanirndorfer.mobtt.domain.user.SupportLink
import at.stefanirndorfer.mobtt.domain.user.UserContext
import kotlinx.coroutines.flow.Flow
import org.koin.core.component.KoinComponent
import org.koin.core.component.get
import org.koin.core.component.inject

object KoinHelper : KoinComponent {
    fun start(environmentKey: String, appVersion: String, xttvApiKey: String, supportUrl: String?, crashRecorder: IosCrashRecorder) {
        val environment = Environment.fromKey(environmentKey)
        forwardUnhandledExceptions(crashRecorder, xttvApiKey)
        initKoin(AppConfig(environment, appVersion, xttvApiKey, supportUrl)) {
            installLogWriters(environment, iosCrashLogWriter(crashRecorder, xttvApiKey))
            // TODO: shrink as tickets 03-06 and 09 bring XTTV-backed repositories; `initKoin` binds those after this and wins.
            if (environment == Environment.Deb || environment == Environment.Dev) {
                modules(fakeDirectoryModule)
            }
        }
    }

    fun getPlatformNameUseCase(): GetPlatformNameUseCase {
        val useCase: GetPlatformNameUseCase by inject()
        return useCase
    }

    fun getObserveUserContextUseCase(): ObserveUserContextUseCase {
        val useCase: ObserveUserContextUseCase by inject()
        return useCase
    }

    fun observeUserContext(): Flow<DataResult<UserContext>> = getObserveUserContextUseCase().invoke().asDataResult()

    fun observeResolvedFavorites(): Flow<DataResult<List<ResolvedFavorite>>> = getObserveResolvedFavoritesUseCase().invoke().asDataResult()

    fun observeHomeFavorites(): Flow<DataResult<List<ResolvedFavorite>>> = getObserveHomeFavoritesUseCase().invoke().asDataResult()

    /** A Refresh of Home: asks XTTV again for the hero, the Favorites and the Next Fixture of each card, and answers a failure instead of what is cached. */
    suspend fun refreshHome(): DataResult<HomeContent> = dataResult { get<RefreshHomeUseCase>().invoke() }

    /** The Next Fixture of one Home card, or null when its Player, Club or Team can no longer be resolved. */
    suspend fun loadHomeNextFixture(card: Favorite): DataResult<HomeNextFixture?> = dataResult { get<GetHomeNextFixtureUseCase>().invoke(card) }

    /** Told when a refresh failed for lack of an internet connection behind cached data, so no screen saw it. */
    fun observeNoConnectionReports(): Flow<Unit> = get<NoConnectionReports>().events

    fun observeMyTeams(): Flow<DataResult<MyTeams>> = getObserveMyTeamsUseCase().invoke().asDataResult()

    /** A Refresh of [observeMyTeams]: asks XTTV again for My Player's Teams, and answers a failure instead of stale data. */
    suspend fun refreshMyTeams(): DataResult<MyTeams> = dataResult { getObserveMyTeamsUseCase().refresh() }

    suspend fun loadClubOverview(clubId: String): DataResult<ClubOverview?> = dataResult { getGetClubOverviewUseCase().invoke(clubId) }

    /** A Refresh of [loadClubOverview]: asks XTTV again, and answers a failure instead of stale data. */
    suspend fun refreshClubOverview(clubId: String): DataResult<ClubOverview?> = dataResult { getGetClubOverviewUseCase().invoke(clubId, forceRefresh = true) }

    suspend fun loadTeamDetail(teamId: String): DataResult<TeamDetail?> = dataResult { getGetTeamDetailUseCase().invoke(teamId) }

    /** A Refresh of [loadTeamDetail]: asks XTTV again for the standing, Fixtures and lineup, and answers a failure instead of stale data. */
    suspend fun refreshTeamDetail(teamId: String): DataResult<TeamDetail?> = dataResult { getGetTeamDetailUseCase().invoke(teamId, forceRefresh = true) }

    suspend fun loadLeagueDetail(leagueId: String): DataResult<LeagueDetail?> = dataResult { getGetLeagueDetailUseCase().invoke(leagueId) }

    /** A Refresh of [loadLeagueDetail]: asks XTTV again, and answers a failure instead of the stale standings. */
    suspend fun refreshLeagueDetail(leagueId: String): DataResult<LeagueDetail?> = dataResult { getGetLeagueDetailUseCase().invoke(leagueId, forceRefresh = true) }

    suspend fun loadLeagueFixtures(leagueId: String): DataResult<List<Fixture>> = dataResult { getGetLeagueFixturesUseCase().invoke(leagueId) }

    /** A Refresh of [loadLeagueFixtures]. */
    suspend fun refreshLeagueFixtures(leagueId: String): DataResult<List<Fixture>> = dataResult { getGetLeagueFixturesUseCase().invoke(leagueId, forceRefresh = true) }

    suspend fun loadFixtureDetail(fixtureId: String): DataResult<FixtureDetail?> = dataResult { getGetFixtureDetailUseCase().invoke(fixtureId) }

    /** A Refresh of [loadFixtureDetail]: asks XTTV again, and answers a failure instead of the stale Fixture. */
    suspend fun refreshFixtureDetail(fixtureId: String): DataResult<FixtureDetail?> = dataResult { getGetFixtureDetailUseCase().invoke(fixtureId, forceRefresh = true) }

    suspend fun loadPlayer(playerId: String): DataResult<Player?> = dataResult { get<GetPlayerUseCase>().invoke(playerId) }

    suspend fun loadPlayerClub(player: Player): DataResult<PlayerClub?> = dataResult { get<GetPlayerClubUseCase>().invoke(player) }

    suspend fun loadPlayerTeams(player: Player): DataResult<PlayerTeams> = dataResult { get<GetPlayerTeamsUseCase>().invoke(player) }

    /** A Refresh of [loadPlayerClub]: asks XTTV again, and answers a failure instead of the stale Club. */
    suspend fun refreshPlayerClub(player: Player): DataResult<PlayerClub?> = dataResult { get<GetPlayerClubUseCase>().invoke(player, forceRefresh = true) }

    /** A Refresh of [loadPlayerTeams]. */
    suspend fun refreshPlayerTeams(player: Player): DataResult<PlayerTeams> = dataResult { get<GetPlayerTeamsUseCase>().invoke(player, forceRefresh = true) }

    /** The developer's tip page, or null when none is set (or it is not an `https://` address): Settings then has no coffee row. */
    fun supportUrl(): String? = get<SupportLink>().url

    /** False until sharing Fixtures is switched on for this build; the Fixture screen then shows no Share button. */
    fun isFixtureSharingEnabled(): Boolean = get<FixtureLinks>().sharingEnabled

    /** The Fixture link that opens [fixtureId] in MobTT (ADR-0011), or null while there is no links domain. */
    fun fixtureLink(fixtureId: String): String? = get<FixtureLinks>().linkTo(fixtureId)

    /** The Fixture id in [url], or null when [url] is not a Fixture link. */
    fun fixtureIdOfLink(url: String): String? = get<FixtureLinks>().fixtureIdOf(url)

    /** The Player link that opens [playerId] in MobTT, or null while there is no links domain. */
    fun playerLink(playerId: String): String? = get<FixtureLinks>().playerLinkTo(playerId)

    /** The Player id in [url], or null when [url] is not a Player link. */
    fun playerIdOfLink(url: String): String? = get<FixtureLinks>().playerIdOf(url)

    /** The League link that opens [leagueId] in MobTT, or null while there is no links domain. */
    fun leagueLink(leagueId: String): String? = get<FixtureLinks>().leagueLinkTo(leagueId)

    /** The League id in [url], or null when [url] is not a League link. */
    fun leagueIdOfLink(url: String): String? = get<FixtureLinks>().leagueIdOf(url)

    /** The Team link that opens [teamId] in MobTT, or null while there is no links domain. */
    fun teamLink(teamId: String): String? = get<FixtureLinks>().teamLinkTo(teamId)

    /** The Team id in [url], or null when [url] is not a Team link. */
    fun teamIdOfLink(url: String): String? = get<FixtureLinks>().teamIdOf(url)

    /** False in builds that may not show Rating histories (ADR-0010); the Player screen then never asks for one. */
    fun isRatingHistoryEnabled(): Boolean = get<GetRatingHistoryUseCase>().isEnabled

    /** True when Rating histories are shown and sharing them is switched on. */
    fun isRatingHistoryShareEnabled(): Boolean = get<GetRatingHistoryUseCase>().isShareEnabled

    /** True when sharing a League's table is switched on. */
    fun isLeagueTableShareEnabled(): Boolean = get<LeagueTableSharing>().enabled

    /** True when sharing a Team is switched on. */
    fun isTeamShareEnabled(): Boolean = get<TeamSharing>().enabled

    /** Ratings Central's own explanation of the Rating, linked from the Rating history's info sheet. */
    fun ratingHistoryExplanationUrl(): String = get<GetRatingHistoryUseCase>().explanationUrl

    /** Success with nil when the Player has no Ratings Central entry. */
    suspend fun loadRatingsCentralId(playerId: String, leagueIds: List<String>): DataResult<String?> = dataResult { get<GetRatingsCentralIdUseCase>().invoke(playerId, leagueIds) }

    suspend fun loadRatingHistory(ratingsCentralId: String): DataResult<RatingHistory> = dataResult { get<GetRatingHistoryUseCase>().invoke(ratingsCentralId) }

    /** A Refresh of [loadRatingHistory]: asks Ratings Central again, and answers a failure instead of the held history. */
    suspend fun refreshRatingHistory(ratingsCentralId: String): DataResult<RatingHistory> = dataResult { get<GetRatingHistoryUseCase>().invoke(ratingsCentralId, forceRefresh = true) }

    /** One visit to Player detail for the Review prompt (ADR-0013). */
    fun startRatingHistoryVisit(): RatingHistoryVisit = get<RatingHistoryVisits>().start()

    /** Emits when a Review prompt is due; the shell asks the system for it. */
    fun reviewPromptRequests(): Flow<Unit> = get<ReviewPromptRequests>().requests

    /** Call once per cold start. */
    suspend fun recordLaunch() = get<RecordLaunchUseCase>().invoke()

    suspend fun loadPlayerRanking(leagueId: String): DataResult<List<PlayerRankingRow>> = dataResult { getGetPlayerRankingUseCase().invoke(leagueId) }

    /** A Refresh of [loadPlayerRanking]. */
    suspend fun refreshPlayerRanking(leagueId: String): DataResult<List<PlayerRankingRow>> = dataResult { getGetPlayerRankingUseCase().invoke(leagueId, forceRefresh = true) }

    suspend fun listAssociations(): DataResult<List<Association>> = dataResult { getListAssociationsUseCase().invoke() }

    suspend fun listAssociationClubs(associationId: String): DataResult<List<Club>> = dataResult { getListAssociationClubsUseCase().invoke(associationId) }

    suspend fun listLeagues(associationId: String): DataResult<List<League>> = dataResult { getListLeaguesUseCase().invoke(associationId) }

    suspend fun listLeaguePlayers(leagueId: String): DataResult<List<PlayerSearchResult>> = dataResult { getListLeaguePlayersUseCase().invoke(leagueId) }

    suspend fun searchClubs(query: String): DataResult<List<Club>> = dataResult { getSearchClubsUseCase().invoke(query) }

    suspend fun listClubPlayers(clubId: String): DataResult<ClubPlayers> = dataResult { getListClubPlayersUseCase().invoke(clubId) }

    /** A Refresh of [listClubPlayers]: asks XTTV again for the Club's Teams and lineups, and answers a failure instead of stale data. */
    suspend fun refreshClubPlayers(clubId: String): DataResult<ClubPlayers> = dataResult { getListClubPlayersUseCase().invoke(clubId, forceRefresh = true) }

    fun getObserveResolvedFavoritesUseCase(): ObserveResolvedFavoritesUseCase {
        val useCase: ObserveResolvedFavoritesUseCase by inject()
        return useCase
    }

    fun getObserveHomeFavoritesUseCase(): ObserveHomeFavoritesUseCase {
        val useCase: ObserveHomeFavoritesUseCase by inject()
        return useCase
    }

    fun getObserveFavoritesUseCase(): ObserveFavoritesUseCase {
        val useCase: ObserveFavoritesUseCase by inject()
        return useCase
    }

    fun getAddFavoriteUseCase(): AddFavoriteUseCase {
        val useCase: AddFavoriteUseCase by inject()
        return useCase
    }

    fun getRemoveFavoriteUseCase(): RemoveFavoriteUseCase {
        val useCase: RemoveFavoriteUseCase by inject()
        return useCase
    }

    fun getRememberPlayerUseCase(): RememberPlayerUseCase {
        val useCase: RememberPlayerUseCase by inject()
        return useCase
    }

    fun getSetMyPlayerUseCase(): SetMyPlayerUseCase {
        val useCase: SetMyPlayerUseCase by inject()
        return useCase
    }

    fun getSetMyClubUseCase(): SetMyClubUseCase {
        val useCase: SetMyClubUseCase by inject()
        return useCase
    }

    fun getListLeaguePlayersUseCase(): ListLeaguePlayersUseCase {
        val useCase: ListLeaguePlayersUseCase by inject()
        return useCase
    }

    fun getListAssociationsUseCase(): ListAssociationsUseCase {
        val useCase: ListAssociationsUseCase by inject()
        return useCase
    }

    fun getListLeaguesUseCase(): ListLeaguesUseCase {
        val useCase: ListLeaguesUseCase by inject()
        return useCase
    }

    fun getListAssociationClubsUseCase(): ListAssociationClubsUseCase {
        val useCase: ListAssociationClubsUseCase by inject()
        return useCase
    }

    fun getListClubPlayersUseCase(): ListClubPlayersUseCase {
        val useCase: ListClubPlayersUseCase by inject()
        return useCase
    }

    fun getSearchClubsUseCase(): SearchClubsUseCase {
        val useCase: SearchClubsUseCase by inject()
        return useCase
    }

    fun getGetClubOverviewUseCase(): GetClubOverviewUseCase {
        val useCase: GetClubOverviewUseCase by inject()
        return useCase
    }

    fun getGetTeamDetailUseCase(): GetTeamDetailUseCase {
        val useCase: GetTeamDetailUseCase by inject()
        return useCase
    }

    fun getGetFixtureDetailUseCase(): GetFixtureDetailUseCase {
        val useCase: GetFixtureDetailUseCase by inject()
        return useCase
    }

    fun getGetLeagueFixturesUseCase(): GetLeagueFixturesUseCase {
        val useCase: GetLeagueFixturesUseCase by inject()
        return useCase
    }

    fun getGetLeagueDetailUseCase(): GetLeagueDetailUseCase {
        val useCase: GetLeagueDetailUseCase by inject()
        return useCase
    }

    fun getObserveMyTeamsUseCase(): ObserveMyTeamsUseCase {
        val useCase: ObserveMyTeamsUseCase by inject()
        return useCase
    }

    fun getGetPlayerRankingUseCase(): GetPlayerRankingUseCase {
        val useCase: GetPlayerRankingUseCase by inject()
        return useCase
    }

    fun getObserveUsageConsentUseCase(): ObserveUsageConsentUseCase {
        val useCase: ObserveUsageConsentUseCase by inject()
        return useCase
    }

    fun getObserveUsageConsentPromptUseCase(): ObserveUsageConsentPromptUseCase {
        val useCase: ObserveUsageConsentPromptUseCase by inject()
        return useCase
    }

    fun getSetUsageConsentUseCase(): SetUsageConsentUseCase {
        val useCase: SetUsageConsentUseCase by inject()
        return useCase
    }
}
