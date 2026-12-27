package com.ridecomp.core.usecase

import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.engine.backup.BackupCrypto
import com.ridecomp.core.engine.map.NetworkStatus
import com.ridecomp.core.engine.recording.LiveRide
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.RideStatus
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
import com.ridecomp.core.testing.FakeNetworkStatusSource
import com.ridecomp.core.testing.FakeRideController
import com.ridecomp.core.testing.RecordingLogger
import com.ridecomp.core.testing.TestDispatcherProvider
import java.io.File
import java.nio.file.Files
import java.time.ZoneOffset
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest

/** One test per bad case of the design ("Kasus terbaik dan terburuk", "Tidak boleh ada duplikasi"). */
@OptIn(ExperimentalCoroutinesApi::class)
@Suppress("LargeClass") // The list of the design in one place.
class RunDriveBackupUseCaseTest {
    private val root: File = Files.createTempDirectory("drive-uc").toFile()
    private val clock = FakeClock()
    private val activities = FakeActivityRepository()
    private val database = FakeBackupDatabase(root)
    private val files = FakeBackupFiles(root)
    private val network = FakeNetworkStatusSource()
    private val controller = FakeRideController()
    private val authorizer = FakeDriveAuthorizer()
    private val api = FakeDriveApi()
    private val store = FakeDriveBackupStore(DriveBackupState(account = "a@example.com", key = KEY, phoneId = "me"))

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    private fun TestScope.useCase() = RunDriveBackupUseCase(
        store,
        DriveUploader(
            DriveCalls(authorizer, api),
            store,
            DriveArchiver(BackupWriter(database, files, activities, FakeBackupManifestCodec(), clock), database, files),
            ZoneOffset.UTC,
            RecordingLogger(),
        ),
        activities,
        DriveConditions(network, controller),
        clock,
        TestDispatcherProvider(StandardTestDispatcher(testScheduler)),
    )

    private suspend fun ride(number: Int = 1) {
        val id = activities.create(NewActivity("u$number", "Ride", number.toLong()))
        activities.finish(id, "Ride", RideTotals(), number + 1L)
        database.ridesStamp = "rides-$number"
        database.allStamp = "all-$number"
    }

    private fun skipped(reason: DriveSkip) = DriveRunResult.Skipped(reason)

    private fun failed(error: DriveError) = DriveRunResult.Failed(error)

    @Test
    fun `a new ride is sent once and opens with the password`() = runTest {
        ride()
        val run = useCase()

        val done = assertIs<DriveRunResult.Done>(run(DriveTrigger.AUTOMATIC))

        assertEquals(1, done.info.rideCount)
        assertEquals(done.info, store.state.value.last)
        assertNull(store.state.value.unsafeSinceMs)
        assertNull(store.state.value.pending)
        val sealed = api.contents.getValue("file1")
        assertTrue(BackupCrypto.isEncrypted(sealed))
        assertTrue(BackupCrypto.decrypt(sealed.inputStream(), PASSWORD.toCharArray()).use { it.readBytes() }.size > 0)
        assertTrue(root.listFiles().orEmpty().none { it.name.startsWith("work") && it.exists() })

        assertEquals(skipped(DriveSkip.NO_CHANGE), run(DriveTrigger.AUTOMATIC))
        assertEquals(skipped(DriveSkip.NO_CHANGE), run(DriveTrigger.MANUAL))
        assertEquals(1, api.files.size)
    }

    @Test
    fun `the button also saves changes that are not rides`() = runTest {
        ride()
        val run = useCase()
        run(DriveTrigger.AUTOMATIC)
        database.allStamp = "new bike"

        assertEquals(skipped(DriveSkip.NO_CHANGE), run(DriveTrigger.AUTOMATIC))
        assertIs<DriveRunResult.Done>(run(DriveTrigger.MANUAL))
    }

    @Test
    fun `the button notices that the backup was deleted on Drive`() = runTest {
        ride()
        val run = useCase()
        run(DriveTrigger.AUTOMATIC)
        api.files.clear()

        assertIs<DriveRunResult.Done>(run(DriveTrigger.MANUAL))
        assertEquals(setOf("file2"), api.files.keys)
    }

    @Test
    fun `an empty phone, a phone without password and a running ride send nothing`() = runTest {
        val run = useCase()
        assertEquals(skipped(DriveSkip.NO_RIDES), run(DriveTrigger.MANUAL))

        ride()
        controller.live.value = LiveRide(status = RideStatus.RECORDING)
        assertEquals(skipped(DriveSkip.RIDE), run(DriveTrigger.MANUAL))

        controller.live.value = LiveRide()
        store.update { it.copy(key = null) }
        assertEquals(skipped(DriveSkip.NO_PASSWORD), run(DriveTrigger.MANUAL))
        // The home card must still come after a week.
        assertNotNull(store.state.value.unsafeSinceMs)
        store.update { DriveBackupState() }
        assertEquals(skipped(DriveSkip.NOT_CONNECTED), run(DriveTrigger.MANUAL))
        assertTrue(api.files.isEmpty())
    }

    @Test
    fun `mobile data only when allowed`() = runTest {
        ride()
        val run = useCase()
        network.status.value = NetworkStatus.OFFLINE
        assertEquals(skipped(DriveSkip.NO_NETWORK), run(DriveTrigger.AUTOMATIC))
        network.status.value = NetworkStatus(isConnected = true, isUnmetered = false)
        assertEquals(skipped(DriveSkip.WAITING_WIFI), run(DriveTrigger.AUTOMATIC))
        assertEquals(skipped(DriveSkip.WAITING_WIFI), run(DriveTrigger.MANUAL))
        assertEquals(clock.nowMs(), store.state.value.unsafeSinceMs)

        assertIs<DriveRunResult.Done>(run(DriveTrigger.MANUAL_MOBILE_DATA))

        ride(2)
        store.update { it.copy(usesMobileData = true) }
        assertIs<DriveRunResult.Done>(run(DriveTrigger.AUTOMATIC))
    }

    @Test
    fun `automatic off still knows that rides are not safe`() = runTest {
        ride()
        store.update { it.copy(isAutomatic = false) }
        val run = useCase()

        assertEquals(skipped(DriveSkip.AUTOMATIC_OFF), run(DriveTrigger.AUTOMATIC))
        assertNotNull(store.state.value.unsafeSinceMs)
        assertIs<DriveRunResult.Done>(run(DriveTrigger.MANUAL))
    }

    @Test
    fun `a ride that starts stops the upload without an error`() = runTest {
        ride()
        api.onSend = { awaitCancellation() }
        val run = useCase()
        var result: DriveRunResult? = null
        val job = launch { result = run(DriveTrigger.AUTOMATIC) }
        runCurrent()
        assertTrue(run.isRunning.value)

        controller.live.value = LiveRide(status = RideStatus.RECORDING)
        job.join()

        assertEquals(skipped(DriveSkip.RIDE), result)
        assertFalse(run.isRunning.value)
        assertNull(store.state.value.problem)
        assertTrue(api.files.isEmpty())
    }

    @Test
    fun `losing Wi-Fi stops the upload when mobile data is not allowed`() = runTest {
        ride()
        api.onSend = {
            network.status.value = NetworkStatus(isConnected = true, isUnmetered = false)
            awaitCancellation()
        }

        assertEquals(skipped(DriveSkip.WAITING_WIFI), useCase()(DriveTrigger.AUTOMATIC))
    }

    @Test
    fun `a full Drive or phone and a damaged database send and delete nothing`() = runTest {
        ride()
        val run = useCase()
        repeat(7) { api.files["old$it"] = DriveBackupFile("old$it", "me", "Phone", 1, 1, null, it.toLong()) }

        api.freeBytes = 1
        assertEquals(failed(DriveError.DRIVE_FULL), run(DriveTrigger.MANUAL))
        assertEquals(DriveError.DRIVE_FULL, store.state.value.problem)
        api.freeBytes = null
        files.free = 1
        assertEquals(failed(DriveError.PHONE_FULL), run(DriveTrigger.MANUAL))
        files.free = Long.MAX_VALUE
        database.isIntact = false
        assertEquals(failed(DriveError.DAMAGED_DATABASE), run(DriveTrigger.MANUAL))

        assertTrue(api.deleted.isEmpty())
        assertTrue(api.sent.isEmpty())
    }

    @Test
    fun `a refused token is dropped once, then the rider must connect again`() = runTest {
        ride()
        api.validTokens = setOf("token2")
        val run = useCase()
        assertIs<DriveRunResult.Done>(run(DriveTrigger.AUTOMATIC))

        ride(2)
        api.validTokens = emptySet()
        assertEquals(failed(DriveError.ACCESS_LOST), run(DriveTrigger.AUTOMATIC))
        assertEquals(4, authorizer.given)
        assertEquals(DriveError.ACCESS_LOST, store.state.value.problem)
        assertNotNull(store.state.value.key)
    }

    @Test
    fun `a broken connection goes on, and a lost reply makes no second file`() = runTest {
        ride()
        val run = useCase()
        api.sendErrors += List(FakeDriveApi.MAX_TRIES - 1) { DriveError.OFFLINE }
        assertIs<DriveRunResult.Done>(run(DriveTrigger.MANUAL))

        ride(2)
        api.sendErrors += List(FakeDriveApi.MAX_TRIES) { DriveError.OFFLINE }
        assertEquals(failed(DriveError.OFFLINE), run(DriveTrigger.MANUAL))
        val id = assertNotNull(store.state.value.pending).fileId
        assertIs<DriveRunResult.Done>(run(DriveTrigger.MANUAL))
        assertEquals(listOf("file1", id), api.sent)
    }

    @Test
    fun `an upload that arrived unseen is recognised at the next start`() = runTest {
        ride()
        api.onSend = { if (api.sent.isNotEmpty()) error("sent twice") }
        api.isReplyLost = true
        val run = useCase()
        // The app dies right after the file arrived.
        val job = launch { run(DriveTrigger.AUTOMATIC) }
        while (api.sent.isEmpty()) runCurrent()
        job.cancel()
        job.join()
        assertNotNull(store.state.value.pending)

        assertIs<DriveRunResult.Done>(run(DriveTrigger.AUTOMATIC))

        assertEquals(1, api.files.size)
        assertNull(store.state.value.pending)
        assertNotNull(store.state.value.last)
    }

    @Test
    fun `a file damaged on the way is removed and pushes nothing out`() = runTest {
        ride()
        repeat(7) { api.files["old$it"] = DriveBackupFile("old$it", "me", "Phone", 1, 1, null, it.toLong()) }
        api.isDamagedOnTheWay = true

        assertEquals(failed(DriveError.CHECKSUM_MISMATCH), useCase()(DriveTrigger.AUTOMATIC))

        assertEquals(listOf("file1"), api.deleted)
        assertNull(store.state.value.last)
    }

    @Test
    fun `only the latest backups of this phone stay`() = runTest {
        val run = useCase()
        api.files["other"] = DriveBackupFile("other", "other phone", "Phone", 1, 1, null, 0)
        repeat(7) {
            ride(it + 1)
            run(DriveTrigger.AUTOMATIC)
        }

        assertEquals(setOf("other", "file3", "file4", "file5", "file6", "file7"), api.files.keys)
    }

    @Test
    fun `two requests at once make one backup`() = runTest {
        ride()
        val run = useCase()
        val results = mutableListOf<DriveRunResult>()
        val jobs = List(2) { launch { results += run(DriveTrigger.AUTOMATIC) } }
        jobs.forEach { it.join() }

        assertIs<DriveRunResult.Done>(results.first())
        assertEquals(skipped(DriveSkip.NO_CHANGE), results.last())
        assertEquals(1, api.files.size)
    }

    @Test
    fun `a password changed during the upload still gets its own backup`() = runTest {
        ride()
        val changed = BackupCrypto.newKey("kopi tanpa gula".toCharArray())
        api.onSend = { store.update { it.copy(key = changed, stamps = null, pending = null) } }
        val run = useCase()
        run(DriveTrigger.AUTOMATIC)
        api.onSend = {}

        assertIs<DriveRunResult.Done>(run(DriveTrigger.MANUAL))
        assertTrue(
            BackupCrypto.decrypt(api.contents.getValue("file2").inputStream(), "kopi tanpa gula".toCharArray())
                .use { it.readBytes() }.isNotEmpty(),
        )
    }

    @Test
    fun `disconnecting during the upload leaves nothing behind on the phone`() = runTest {
        ride()
        api.onSend = { store.update { DriveBackupState() } }

        useCase()(DriveTrigger.AUTOMATIC)

        assertEquals(DriveBackupState(), store.state.value)
    }

    @Test
    fun `an unforeseen error is told and does not crash or repeat at once`() = runTest {
        ride()
        database.snapshotError = IllegalStateException("broken")
        val run = useCase()

        assertEquals(failed(DriveError.WRITE_FAILED), run(DriveTrigger.AUTOMATIC))
        assertEquals(DriveError.WRITE_FAILED, store.state.value.problem)
        assertTrue(api.files.isEmpty())
    }

    @Test
    fun `an automatic run notices a deleted backup, once a day`() = runTest {
        ride()
        val run = useCase()
        run(DriveTrigger.AUTOMATIC)
        assertEquals(skipped(DriveSkip.NO_CHANGE), run(DriveTrigger.AUTOMATIC))
        api.files.clear()
        assertEquals(skipped(DriveSkip.NO_CHANGE), run(DriveTrigger.AUTOMATIC))

        clock.advanceBy(DriveConfig.LOOK_EVERY_MS)
        assertIs<DriveRunResult.Done>(run(DriveTrigger.AUTOMATIC))
        assertEquals(setOf("file2"), api.files.keys)
    }

    @Test
    fun `a failed automatic run waits, the button and a new ride do not`() = runTest {
        ride()
        api.freeBytes = 0
        val run = useCase()
        assertEquals(failed(DriveError.DRIVE_FULL), run(DriveTrigger.AUTOMATIC))
        assertEquals(skipped(DriveSkip.JUST_FAILED), run(DriveTrigger.AUTOMATIC))
        assertEquals(failed(DriveError.DRIVE_FULL), run(DriveTrigger.MANUAL))
        ride(2)
        assertEquals(failed(DriveError.DRIVE_FULL), run(DriveTrigger.AUTOMATIC))
        clock.advanceBy(DriveConfig.RETRY_AFTER_MS)
        api.freeBytes = null
        assertIs<DriveRunResult.Done>(run(DriveTrigger.AUTOMATIC))
    }

    @Test
    fun `a full Drive is noticed before the archive is made`() = runTest {
        ride()
        val run = useCase()
        run(DriveTrigger.AUTOMATIC)
        ride(2)
        api.freeBytes = 1

        assertEquals(failed(DriveError.DRIVE_FULL), run(DriveTrigger.AUTOMATIC))
        assertEquals(1, database.snapshots)
    }

    @Test
    fun `disconnecting stops the upload itself`() = runTest {
        ride()
        api.onSend = {
            store.update { DriveBackupState() }
            awaitCancellation()
        }

        assertEquals(skipped(DriveSkip.ACCOUNT_CHANGED), useCase()(DriveTrigger.AUTOMATIC))
        assertTrue(api.files.isEmpty())
    }

    @Test
    fun `a damaged file that could not be deleted goes before the next backup`() = runTest {
        ride()
        api.isDamagedOnTheWay = true
        api.deleteError = DriveError.SERVER
        val run = useCase()
        assertEquals(failed(DriveError.CHECKSUM_MISMATCH), run(DriveTrigger.MANUAL))
        assertEquals("file1", assertNotNull(store.state.value.pending).fileId)

        api.isDamagedOnTheWay = false
        api.deleteError = null
        assertIs<DriveRunResult.Done>(run(DriveTrigger.MANUAL))
        assertEquals(setOf("file2"), api.files.keys)
    }

    @Test
    fun `the status counts rides that are only on this phone`() = runTest {
        ride()
        val run = useCase()
        val observe = ObserveDriveBackupUseCase(store, authorizer, activities, run, clock)
        assertFalse(observe().first().isSafe)
        assertEquals(1, observe().first().unsafeRides)

        run(DriveTrigger.AUTOMATIC)

        with(observe().first()) {
            assertTrue(isSafe)
            assertEquals(DriveRun(1, DriveTrigger.AUTOMATIC, DriveRunResult.Done(checkNotNull(state.last))), lastRun)
        }
        ride(2)
        assertEquals(1, observe().first().unsafeRides)
    }

    private companion object {
        const val PASSWORD = "sepeda biru 7"
        val KEY = BackupCrypto.newKey(PASSWORD.toCharArray())
    }
}
