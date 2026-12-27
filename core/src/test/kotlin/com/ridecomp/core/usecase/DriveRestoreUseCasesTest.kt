package com.ridecomp.core.usecase

import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.testing.FakeBackupFiles
import com.ridecomp.core.testing.FakeDriveApi
import com.ridecomp.core.testing.FakeDriveAuthorizer
import com.ridecomp.core.testing.TestDispatcherProvider
import com.ridecomp.core.util.Outcome
import java.io.File
import java.nio.file.Files
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DriveRestoreUseCasesTest {
    private val root: File = Files.createTempDirectory("drive-restore").toFile()
    private val files = FakeBackupFiles(root)
    private val api = FakeDriveApi()
    private val calls = DriveCalls(FakeDriveAuthorizer(), api)

    @AfterTest
    fun cleanUp() {
        root.deleteRecursively()
    }

    private fun TestScope.download() = DownloadDriveBackupUseCase(
        calls,
        files,
        TestDispatcherProvider(StandardTestDispatcher(testScheduler)),
    )

    private fun backup(size: Long, content: String = "12345"): DriveBackupFile {
        api.contents["f"] = content.toByteArray()
        return DriveBackupFile("f", "old", "Old phone", 3, size, null, 1)
    }

    @Test
    fun `a whole file is ready for the normal restore`() = runTest {
        val use = download()

        assertEquals(Outcome.Success("download.rcbackup"), use(backup(size = 5)))
        assertEquals("12345", files.downloadFile().readText())

        use.clear()
        assertFalse(files.downloadFile().exists())
    }

    @Test
    fun `half a file, a huge one or a full phone leave nothing behind`() = runTest {
        val use = download()
        assertEquals(Outcome.Failure(DriveError.BAD_RESPONSE), use(backup(size = 9)))
        assertEquals(Outcome.Failure(DriveError.BAD_RESPONSE), use(backup(size = Long.MAX_VALUE)))
        files.free = 5
        assertEquals(Outcome.Failure(DriveError.PHONE_FULL), use(backup(size = 5)))
        assertFalse(files.downloadFile().exists())
    }
}
