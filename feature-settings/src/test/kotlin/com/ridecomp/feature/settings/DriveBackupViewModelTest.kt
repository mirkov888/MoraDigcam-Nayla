package com.ridecomp.feature.settings

import com.ridecomp.core.engine.backup.PasswordProblem
import com.ridecomp.core.engine.map.NetworkStatus
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.RideTotals
import com.ridecomp.core.repository.NewActivity
import com.ridecomp.core.testing.FakeActivityRepository
import com.ridecomp.core.testing.FakeBackupDatabase
import com.ridecomp.core.testing.FakeBackupFiles
import com.ridecomp.core.testing.FakeBackupManifestCodec
import com.ridecomp.core.testing.FakeClock
import com.ridecomp.core.testing.FakeDriveApi
import com.ridecomp.core.testing.FakeDriveAuthorizer
import com.ridecomp.core.testing.FakeDriveBackupStore
import com.ridecomp.core.testing.FakeIdGenerator
import com.ridecomp.core.testing.FakeNetworkStatusSource
import com.ridecomp.core.testing.FakeRideController
import com.ridecomp.core.testing.RecordingLogger
import com.ridecomp.core.testing.TestDispatcherProvider
import com.ridecomp.core.usecase.BackupWriter
import com.ridecomp.core.usecase.CheckDrivePasswordUseCase
import com.ridecomp.core.usecase.ConnectDriveUseCase
import com.ridecomp.core.usecase.DisconnectDriveUseCase
import com.ridecomp.core.usecase.DownloadDriveBackupUseCase
import com.ridecomp.core.usecase.DriveArchiver
import com.ridecomp.core.usecase.DriveBackupRequests
import com.ridecomp.core.usecase.DriveCalls
import com.ridecomp.core.usecase.DriveConditions
import com.ridecomp.core.usecase.DriveUploader
import com.ridecomp.core.usecase.ListDriveBackupsUseCase
import com.ridecomp.core.usecase.ObserveDriveBackupUseCase
import com.ridecomp.core.usecase.RunDriveBackupUseCase
import com.ridecomp.core.usecase.SetDriveOptionsUseCase
import com.ridecomp.core.usecase.SetDrivePasswordUseCase
import com.ridecomp.feature.settings.viewmodel.DriveBackupDialog
import com.ridecomp.feature.settings.viewmodel.DriveBackupEffect
import com.ridecomp.feature.settings.viewmodel.DriveBackupPage
import com.ridecomp.feature.settings.viewmodel.DriveBackupUiEvent
import com.ridecomp.feature.settings.viewmodel.DriveBackupUseCases
import com.ridecomp.feature.settings.viewmodel.DriveBackupViewModel
import java.io.File
import java.nio.file.Files
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.BeforeTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain

@OptIn(ExperimentalCoroutinesApi::class)
class DriveBackupViewModelTest {
    private val dispatcher = UnconfinedTestDispatcher()
    private val root: File = Files.createTempDirectory("drive-vm").toFile()
    private val authorizer = FakeDriveAuthorizer()
    private val api = FakeDriveApi()
    private val store = FakeDriveBackupStore()
    private val network = FakeNetworkStatusSource()
    private val activities = FakeActivityRepository()
    private val app = CoroutineScope(dispatcher)

    @BeforeTest
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @AfterTest
    fun tearDown() {
        app.cancel()
        Dispatchers.resetMain()
        root.deleteRecursively()
    }

    private fun viewModel(): DriveBackupViewModel {
        val dispatchers = TestDispatcherProvider(dispatcher)
        val clock = FakeClock()
        val files = FakeBackupFiles(root)
        val database = FakeBackupDatabase(root)
        val calls = DriveCalls(authorizer, api)
        val writer = BackupWriter(database, files, activities, FakeBackupManifestCodec(), clock)
        val run = RunDriveBackupUseCase(
            store,
            DriveUploader(calls, store, DriveArchiver(writer, database, files), ZoneOffset.UTC, RecordingLogger()),
            activities,
            DriveConditions(network, FakeRideController()),
            clock,
            dispatchers,
        )
        val requests = DriveBackupRequests()
        // The app's part (AppViewModel).
        app.launch { requests.flow.collect { run(it) } }
        return DriveBackupViewModel(
            DriveBackupUseCases(
                ObserveDriveBackupUseCase(store, authorizer, activities, run, clock),
                requests,
                ConnectDriveUseCase(authorizer, calls, store, FakeIdGenerator()),
                DisconnectDriveUseCase(authorizer, store),
                SetDrivePasswordUseCase(store, clock, dispatchers),
                CheckDrivePasswordUseCase(store, dispatchers),
                SetDriveOptionsUseCase(store),
                ListDriveBackupsUseCase(calls),
                DownloadDriveBackupUseCase(calls, files, dispatchers),
            ),
        )
    }

    private suspend fun ride() {
        val id = activities.create(NewActivity("u1", "Ride", 1))
        activities.finish(id, "Ride", RideTotals(), 2)
    }

    private fun DriveBackupViewModel.setPassword(password: String) {
        onEvent(DriveBackupUiEvent.Password(password))
        onEvent(DriveBackupUiEvent.PasswordConfirm(password))
        onEvent(DriveBackupUiEvent.PasswordNoted(true))
        onEvent(DriveBackupUiEvent.SavePassword)
    }

    @Test
    fun `consent, password, first backup`() = runTest(dispatcher) {
        ride()
        authorizer.needsConsent = true
        val viewModel = viewModel()
        viewModel.onEvent(DriveBackupUiEvent.Connect)
        assertIs<DriveBackupEffect.ShowConsent>(viewModel.effects.first())

        authorizer.needsConsent = false
        viewModel.onEvent(DriveBackupUiEvent.ConsentClosed(isAccepted = true))
        assertEquals(DriveBackupPage.PASSWORD, viewModel.uiState.value.page)

        viewModel.onEvent(DriveBackupUiEvent.Password("sepeda biru 7"))
        viewModel.onEvent(DriveBackupUiEvent.PasswordConfirm("sepeda biru 7"))
        assertFalse(viewModel.uiState.value.canSavePassword)
        viewModel.setPassword("1234567890")
        assertEquals(PasswordProblem.TOO_EASY, viewModel.uiState.value.passwordProblem)
        viewModel.setPassword("sepeda biru 7")

        with(viewModel.uiState.value) {
            assertEquals(DriveBackupPage.HOME, page)
            assertEquals("", password)
            assertTrue(checkNotNull(status).isSafe)
        }
        assertEquals(1, api.files.size)
    }

    @Test
    fun `access refused twice is an error, not a loop`() = runTest(dispatcher) {
        authorizer.needsConsent = true
        val viewModel = viewModel()

        viewModel.onEvent(DriveBackupUiEvent.ConsentClosed(isAccepted = false))
        assertNull(viewModel.uiState.value.error)
        viewModel.onEvent(DriveBackupUiEvent.ConsentClosed(isAccepted = true))

        assertEquals(DriveError.ACCESS_LOST, viewModel.uiState.value.error)
        assertFalse(viewModel.uiState.value.isWorking)
    }

    @Test
    fun `backups on the account are offered first, one opens in the normal restore`() = runTest(dispatcher) {
        api.files["f"] = DriveBackupFile("f", "old", "Old phone", 3, 5, null, 1)
        api.contents["f"] = "12345".toByteArray()
        val viewModel = viewModel()
        viewModel.onEvent(DriveBackupUiEvent.Connect)
        assertEquals(DriveBackupPage.PICK, viewModel.uiState.value.page)
        assertTrue(viewModel.uiState.value.canStartFresh)

        viewModel.onEvent(DriveBackupUiEvent.Pick(viewModel.uiState.value.backups.single()))

        assertEquals(DriveBackupEffect.OpenRestore("download.rcbackup"), viewModel.effects.first())
    }

    @Test
    fun `without Wi-Fi the button asks for mobile data, opening the screen does not`() = runTest(dispatcher) {
        ride()
        network.status.value = NetworkStatus(isConnected = true, isUnmetered = false)
        val viewModel = viewModel()
        viewModel.onEvent(DriveBackupUiEvent.Connect)
        viewModel.setPassword("sepeda biru 7")
        assertEquals(DriveBackupDialog.MOBILE_DATA, viewModel.uiState.value.dialog)
        viewModel.onEvent(DriveBackupUiEvent.DialogDismissed)
        viewModel.onEvent(DriveBackupUiEvent.Automatic(isOn = true))
        assertNull(viewModel.uiState.value.dialog)
        assertTrue(api.files.isEmpty())

        viewModel.onEvent(DriveBackupUiEvent.UseMobileDataOnce)

        assertEquals(1, api.files.size)
        assertFalse(store.state.value.usesMobileData)
    }

    @Test
    fun `disconnecting keeps the files`() = runTest(dispatcher) {
        ride()
        val viewModel = viewModel()
        viewModel.onEvent(DriveBackupUiEvent.Connect)
        viewModel.setPassword("sepeda biru 7")

        viewModel.onEvent(DriveBackupUiEvent.AskDisconnect)
        assertEquals(DriveBackupDialog.DISCONNECT, viewModel.uiState.value.dialog)
        viewModel.onEvent(DriveBackupUiEvent.Disconnect)

        assertNull(store.state.value.account)
        assertEquals(1, api.files.size)
    }
}
