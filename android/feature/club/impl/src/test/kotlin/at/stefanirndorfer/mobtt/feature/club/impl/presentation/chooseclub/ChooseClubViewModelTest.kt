package at.stefanirndorfer.mobtt.feature.club.impl.presentation.chooseclub

import at.stefanirndorfer.mobtt.core.analytics.AnalyticsSource
import at.stefanirndorfer.mobtt.core.analytics.LoggedEvent
import at.stefanirndorfer.mobtt.core.analytics.RecordingAnalyticsTracker
import at.stefanirndorfer.mobtt.core.ui.directory.models.DirectoryLoadFailure
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarController
import at.stefanirndorfer.mobtt.core.ui.snackbar.SnackbarMessage
import at.stefanirndorfer.mobtt.domain.club.ListAssociationClubsUseCase
import at.stefanirndorfer.mobtt.domain.club.ListAssociationsUseCase
import at.stefanirndorfer.mobtt.domain.user.SetMyClubUseCase
import at.stefanirndorfer.mobtt.domain.user.UserSelection
import at.stefanirndorfer.mobtt.feature.club.impl.presentation.FakeClubData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Before
import org.junit.Test
import kotlin.test.assertEquals

@OptIn(ExperimentalCoroutinesApi::class)
class ChooseClubViewModelTest {
    private val data = FakeClubData()
    private val snackbar = SnackbarController()
    private val analytics = RecordingAnalyticsTracker()

    @Before
    fun setUp() = Dispatchers.setMain(UnconfinedTestDispatcher())

    @After
    fun tearDown() = Dispatchers.resetMain()

    private fun viewModel(source: String = AnalyticsSource.HOME) = ChooseClubViewModel(ListAssociationsUseCase(data), ListAssociationClubsUseCase(data), SetMyClubUseCase(data), source, snackbar, analytics)

    @Test
    fun choosingAnAssociationThenAClubSavesMyClubAndFinishes() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ChooseClubAction.AssociationRowClicked)
        viewModel.onAction(ChooseClubAction.PickerEntryClicked("a1"))
        viewModel.onAction(ChooseClubAction.ClubRowClicked)
        viewModel.onAction(ChooseClubAction.PickerEntryClicked("c1"))

        assertEquals(listOf<UserSelection>(UserSelection.MyClub("c1")), data.saved)
        assertEquals(ChooseClubEvent.Chosen, viewModel.events.first())
    }

    @Test
    fun noConnectionWhileASheetLoadsShowsOneSnackbarAndOneEvent() = runTest {
        data.unavailable = true
        data.offline = true
        val viewModel = viewModel()

        viewModel.onAction(ChooseClubAction.AssociationRowClicked)

        assertEquals(listOf(SnackbarMessage.noConnection(onRetry = null)), snackbar.messages)
        assertEquals(listOf(LoggedEvent("no_connection_shown", mapOf("screen" to "choose_club"))), analytics.events.filter { it.name == "no_connection_shown" })
        assertEquals(DirectoryLoadFailure.NoConnection, viewModel.uiState.value.sheet?.failure)
    }

    @Test
    fun aSheetFailureThatIsNotNoConnectionShowsNoSnackbar() = runTest {
        data.unavailable = true
        val viewModel = viewModel()

        viewModel.onAction(ChooseClubAction.AssociationRowClicked)

        assertEquals(emptyList(), snackbar.messages)
        assertEquals(DirectoryLoadFailure.Unavailable, viewModel.uiState.value.sheet?.failure)
    }

    @Test
    fun aSheetThatLoadedHasNoFailure() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ChooseClubAction.AssociationRowClicked)

        assertEquals(null, viewModel.uiState.value.sheet?.failure)
    }

    @Test
    fun theClubRowDoesNothingUntilAnAssociationIsChosen() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ChooseClubAction.ClubRowClicked)

        assertEquals(null, viewModel.uiState.value.sheet)
    }

    @Test
    fun reportsTheScreenViewAndTheClubChosenFromHome() = runTest {
        val viewModel = viewModel()

        viewModel.onAction(ChooseClubAction.AssociationRowClicked)
        viewModel.onAction(ChooseClubAction.PickerEntryClicked("a1"))
        viewModel.onAction(ChooseClubAction.ClubRowClicked)
        viewModel.onAction(ChooseClubAction.PickerEntryClicked("c1"))

        assertEquals(
            listOf(
                LoggedEvent("screen_view", mapOf("firebase_screen" to "choose_club", "firebase_screen_class" to "choose_club")),
                LoggedEvent("my_club_selected", mapOf("source" to "home")),
            ),
            analytics.events,
        )
    }

    @Test
    fun choosingFromSettingsReportsTheChoiceFromSettings() = runTest {
        val viewModel = viewModel(AnalyticsSource.SETTINGS)

        viewModel.onAction(ChooseClubAction.AssociationRowClicked)
        viewModel.onAction(ChooseClubAction.PickerEntryClicked("a1"))
        viewModel.onAction(ChooseClubAction.ClubRowClicked)
        viewModel.onAction(ChooseClubAction.PickerEntryClicked("c1"))

        assertEquals(LoggedEvent("my_club_selected", mapOf("source" to "settings")), analytics.events.last())
    }
}
