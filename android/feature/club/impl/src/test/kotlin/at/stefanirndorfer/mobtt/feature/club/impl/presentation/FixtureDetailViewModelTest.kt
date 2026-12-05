package at.stefanirndorfer.mobtt.feature.club.impl.presentation

import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.Fixture
import at.stefanirndorfer.mobtt.domain.club.FixtureDetail
import at.stefanirndorfer.mobtt.domain.club.FixtureLinks
import at.stefanirndorfer.mobtt.domain.club.FixtureScore
import at.stefanirndorfer.mobtt.domain.club.FixtureStatus
import at.stefanirndorfer.mobtt.domain.club.GetFixtureDetailUseCase
import at.stefanirndorfer.mobtt.domain.club.VenueAddress
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.FixtureDetailViewModel
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.models.FixtureDetailAction
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.models.FixtureDetailEvent
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.fixturedetail.models.FixtureDetailUiState
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertTrue
import kotlin.time.Instant

@OptIn(ExperimentalCoroutinesApi::class)
class FixtureDetailViewModelTest {
    private val data = FakeClubData()
    private val analytics = RecordingAnalyticsTracker()
    private val snackbar = SnackbarController()
    private val detail = FixtureDetail(
        fixture = Fixture(
            id = "f1",
            homeTeamId = "t1",
            homeTeamName = "Olympic 1",
            awayTeamId = "t2",
            awayTeamName = "Olympic 2",
            startsAt = Instant.fromEpochSeconds(1_800_000_000),
            venue = null,
            status = FixtureStatus.Scheduled,
        ),
        address = null,
        matches = emptyList(),
    )

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun TestScope.viewModel(sharingEnabled: Boolean = true, linksHost: String? = "links.mobtt.example"): FixtureDetailViewModel {
        val links = FixtureLinks(host = linksHost, sharingEnabled = sharingEnabled)
        val viewModel = FixtureDetailViewModel("f1", GetFixtureDetailUseCase(data), links, snackbar, analytics)
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.uiState.collect {} }
        return viewModel
    }

    @Test
    fun aKnownFixtureIsShownAsContent() = runTest {
        data.fixtureDetail = detail

        assertEquals(FixtureDetailUiState.Content(detail, canShare = true), viewModel().uiState.value)
    }

    @Test
    fun anUnknownFixtureShowsTheErrorState() = runTest {
        assertEquals(FixtureDetailUiState.Error, viewModel().uiState.value)
    }

    @Test
    fun unavailableDataShowsErrorAndRetryRecovers() = runTest {
        data.fixtureDetail = detail
        data.unavailable = true
        val viewModel = viewModel()
        assertEquals(FixtureDetailUiState.Error, viewModel.uiState.value)

        data.unavailable = false
        viewModel.onAction(FixtureDetailAction.RetryClicked)

        assertIs<FixtureDetailUiState.Content>(viewModel.uiState.value)
    }

    @Test
    fun noConnectionShowsTheErrorAndOneSnackbarAndEvent() = runTest {
        data.unavailable = true
        data.offline = true

        val viewModel = viewModel()

        assertEquals(FixtureDetailUiState.Error, viewModel.uiState.value)
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "fixture_detail"))), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun aFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        data.unavailable = true

        val viewModel = viewModel()

        assertEquals(FixtureDetailUiState.Error, viewModel.uiState.value)
        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), analytics.events.filter { it.name == "no_connection_shown" })
    }

    @Test
    fun theSnackbarRetryReloadsTheFixture() = runTest {
        data.fixtureDetail = detail
        data.unavailable = true
        data.offline = true
        val viewModel = viewModel()

        data.unavailable = false
        snackbar.messages.single().onAction?.invoke()

        assertIs<FixtureDetailUiState.Content>(viewModel.uiState.value)
    }

    @Test
    fun aRetryThatFailsAgainWhileTheSnackbarIsUpAddsNoSecondOne() = runTest {
        data.unavailable = true
        data.offline = true
        val viewModel = viewModel()

        viewModel.onAction(FixtureDetailAction.RetryClicked)

        assertEquals(1, snackbar.messages.size)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
    }

    @Test
    fun tappingATeamSendsAnOpenTeamEvent() = runTest {
        val viewModel = viewModel()
        val events = mutableListOf<FixtureDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(FixtureDetailAction.TeamClicked("t2"))

        assertEquals(listOf<FixtureDetailEvent>(FixtureDetailEvent.OpenTeam("t2")), events)
    }

    @Test
    fun reportsTheScreenViewAndTheTeamOpened() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(FixtureDetailAction.TeamClicked("t1"))

        assertEquals(
            listOf(
                LoggedEvent("screen_view", mapOf("firebase_screen" to "fixture_detail", "firebase_screen_class" to "fixture_detail")),
                LoggedEvent("detail_opened", mapOf("kind" to "team", "from" to "fixture_detail")),
            ),
            analytics.events,
        )
    }

    @Test
    fun withSharingOffTheFixtureCannotBeShared() = runTest {
        data.fixtureDetail = detail

        assertEquals(FixtureDetailUiState.Content(detail, canShare = false), viewModel(sharingEnabled = false).uiState.value)
    }

    @Test
    fun sharingSendsTheFixtureWithItsLinkAndReportsItsStatus() = runTest {
        val finished = detail.copy(fixture = detail.fixture.copy(status = FixtureStatus.Finished(FixtureScore(6, 4))))
        data.fixtureDetail = finished
        val viewModel = viewModel()
        val events = mutableListOf<FixtureDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(FixtureDetailAction.ShareClicked)

        assertEquals(listOf<FixtureDetailEvent>(FixtureDetailEvent.Share(finished, "https://links.mobtt.example/f/f1")), events)
        assertEquals(LoggedEvent("fixture_share_tapped", mapOf("status" to "finished")), analytics.events.last())
    }

    @Test
    fun sharingAScheduledFixtureReportsItAsScheduled() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel()

        viewModel.onAction(FixtureDetailAction.ShareClicked)

        assertEquals(LoggedEvent("fixture_share_tapped", mapOf("status" to "scheduled")), analytics.events.last())
    }

    @Test
    fun tappingTheVenueOpensItsSearchTextAndReportsTheFixtureStatus() = runTest {
        val withVenue = detail.copy(
            fixture = detail.fixture.copy(venue = "Sporthalle Olympic", status = FixtureStatus.Finished(FixtureScore(6, 4))),
            address = VenueAddress(street = null, postalCode = null, city = "Wien"),
        )
        data.fixtureDetail = withVenue
        val viewModel = viewModel()
        val events = mutableListOf<FixtureDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(FixtureDetailAction.VenueClicked)

        assertEquals(listOf<FixtureDetailEvent>(FixtureDetailEvent.OpenVenue("Sporthalle Olympic, Wien")), events)
        assertEquals(LoggedEvent("fixture_venue_tapped", mapOf("status" to "finished")), analytics.events.last())
    }

    @Test
    fun withoutAVenueTappingDoesNothing() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel()
        val events = mutableListOf<FixtureDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }
        val logged = analytics.events.size

        viewModel.onAction(FixtureDetailAction.VenueClicked)

        assertEquals(emptyList(), events)
        assertEquals(logged, analytics.events.size)
    }

    @Test
    fun withoutALinksDomainTheFixtureIsSharedWithoutALink() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel(linksHost = null)
        val events = mutableListOf<FixtureDetailEvent>()
        backgroundScope.launch(UnconfinedTestDispatcher(testScheduler)) { viewModel.events.collect(events::add) }

        viewModel.onAction(FixtureDetailAction.ShareClicked)

        assertEquals(listOf<FixtureDetailEvent>(FixtureDetailEvent.Share(detail, link = null)), events)
    }

    private fun FixtureDetailViewModel.content() = assertIs<FixtureDetailUiState.Content>(uiState.value)

    private fun FixtureDetailViewModel.pull() = onAction(FixtureDetailAction.RefreshRequested)

    private fun pulls() = analytics.events.filter { it.name == "pull_to_refresh" }

    private val played = detail.copy(fixture = detail.fixture.copy(status = FixtureStatus.Finished(FixtureScore(9, 7))))

    @Test
    fun aPullKeepsTheContentRaisesThenClearsTheRefreshingFlagAndReportsSuccess() = runTest {
        data.fixtureDetail = detail
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel()
        data.forcedFixtureDetailGate = gate

        viewModel.pull()

        assertTrue(viewModel.content().isRefreshing)
        assertEquals(detail, viewModel.content().detail)
        gate.complete(Unit)
        assertFalse(viewModel.content().isRefreshing)
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "fixture_detail", "result" to "success"))), pulls())
        assertEquals(emptyList(), snackbar.messages)
    }

    @Test
    fun aPullReplacesTheFixtureWithTheFreshRead() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel()

        data.fixtureDetail = played
        viewModel.pull()

        assertEquals(played, viewModel.content().detail)
        assertEquals(1, data.forcedReads)
    }

    @Test
    fun aPullThatFailsWithNoConnectionShowsTheOfflineSnackbarOnceAndKeepsTheContent() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel()
        val before = viewModel.content()
        data.unavailable = true
        data.offline = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = {})), snackbar.messages)
        assertEquals(1, analytics.events.count { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "fixture_detail", "result" to "failure"))), pulls())
    }

    @Test
    fun aPullThatFailsForAnotherReasonShowsCouldntRefreshAndKeepsTheContent() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel()
        val before = viewModel.content()
        data.unavailable = true

        viewModel.pull()

        assertEquals(before, viewModel.content())
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
        assertTrue(analytics.events.none { it.name == "no_connection_shown" })
        assertEquals(listOf(LoggedEvent("pull_to_refresh", mapOf("screen" to "fixture_detail", "result" to "failure"))), pulls())
    }

    @Test
    fun aPullForAFixtureThatIsGoneIsAFailureAndKeepsTheContent() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel()
        data.fixtureDetail = null

        viewModel.pull()

        assertEquals(detail, viewModel.content().detail)
        assertEquals(listOf(SnackbarMessage.refreshFailed()), snackbar.messages)
    }

    @Test
    fun theOfflineSnackbarOfAPullRetriesThePull() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel()
        data.unavailable = true
        data.offline = true
        viewModel.pull()

        data.unavailable = false
        data.fixtureDetail = played
        snackbar.messages.single().onAction?.invoke()

        assertEquals(played, viewModel.content().detail)
    }

    @Test
    fun aPullWhileLoadingDoesNothing() = runTest {
        data.fixtureDetail = detail
        data.fixtureDetailGate = CompletableDeferred()
        val viewModel = viewModel()
        assertEquals(FixtureDetailUiState.Loading, viewModel.uiState.value)

        viewModel.pull()

        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aPullOnTheErrorScreenDoesNothing() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.pull()

        assertEquals(FixtureDetailUiState.Error, viewModel.uiState.value)
        assertEquals(0, data.forcedReads)
        assertEquals(emptyList(), snackbar.messages)
        assertEquals(emptyList(), pulls())
    }

    @Test
    fun aSecondPullWhileOneRunsIsIgnored() = runTest {
        data.fixtureDetail = detail
        val gate = CompletableDeferred<Unit>()
        val viewModel = viewModel()
        data.forcedFixtureDetailGate = gate

        viewModel.pull()
        viewModel.pull()
        gate.complete(Unit)

        assertEquals(1, data.forcedReads)
        assertEquals(1, pulls().size)
    }

    @Test
    fun retryAfterAPullReloadsFromTheCache() = runTest {
        data.fixtureDetail = detail
        val viewModel = viewModel()
        data.fixtureDetail = played
        viewModel.pull()
        assertEquals(played, viewModel.content().detail)

        data.fixtureDetail = detail
        viewModel.onAction(FixtureDetailAction.RetryClicked)

        assertEquals(detail, viewModel.content().detail)
    }
}
