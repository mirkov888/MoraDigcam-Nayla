package com.ridecomp.platform.drive

import com.ridecomp.core.engine.backup.BackupKey
import com.ridecomp.core.model.DriveAccount
import com.ridecomp.core.model.DriveBackupInfo
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.DriveStamps
import com.ridecomp.core.model.DriveUpload
import com.ridecomp.core.model.PendingDriveUpload
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import org.json.JSONObject

class DriveJsonTest {
    private val state = DriveBackupState(
        account = "a@example.com",
        key = BackupKey(ByteArray(32) { it.toByte() }, ByteArray(16) { 9 }, 600_000),
        phoneId = "me",
        isAutomatic = false,
        usesMobileData = true,
        last = DriveBackupInfo(5, 6, 7),
        lastFileId = "f1",
        stamps = DriveStamps("r", "a"),
        pending = PendingDriveUpload("f2", DriveStamps("r2", "a2"), DriveBackupInfo(8, 9, 10), "abc"),
        problem = DriveError.DRIVE_FULL,
        unsafeSinceMs = 11,
        passwordSetAtMs = 12,
        isPasswordChecked = true,
    )

    private fun flip(bytes: ByteArray) = bytes.map { (it.toInt() xor 0x55).toByte() }.toByteArray()

    @Test
    fun `the state survives a round trip, and an unreadable key costs only the key`() {
        val text = DriveJson.encodeState(state, ::flip)

        assertEquals(state, DriveJson.decodeState(text, ::flip))
        assertEquals(state.copy(key = null), DriveJson.decodeState(text) { null })
        assertFalse("600000" in text)
        assertEquals(
            DriveBackupState(),
            DriveJson.decodeState(DriveJson.encodeState(DriveBackupState(), ::flip), ::flip),
        )
        assertNull(DriveJson.decodeState("{", ::flip))
    }

    private fun file(id: String, marks: String, size: String = "\"10\"", extra: String = "") =
        """{"id":"$id","size":$size,"createdTime":"2026-12-27T01:40:45.164Z","appProperties":$marks$extra}"""

    @Test
    fun `only whole files with our marks are listed`() {
        val marks = """{"ridecomp":"backup","phoneId":"me","phoneName":"Pixel","rides":"12"}"""
        val text = """{"files":[${file("ok", marks)},${file("foreign", "{}")},${file("empty", marks, "\"0\"")},
            ${file("bad id/..", marks)},${file("binned", marks, extra = ",\"trashed\":true")},7],"nextPageToken":"n"}"""

        val page = checkNotNull(DriveJson.page(text))

        assertEquals(listOf("ok"), page.files.map { it.id })
        assertEquals("n", page.nextPage)
        with(page.files.single()) {
            assertEquals(12, rideCount)
            assertEquals(1_798_335_645_164, createdAtMs)
        }
        assertNull(DriveJson.page("""{"error":1}"""))
    }

    @Test
    fun `what is sent comes back as our file`() {
        val sent = JSONObject(DriveJson.newFile(DriveUpload("f", "d", "n", "me", "x".repeat(200), 3, 10)))
        val reply = sent.put("size", "10").put("createdTime", "2026-12-27T01:40:45Z").toString()

        val file = checkNotNull(DriveJson.file(reply))

        assertEquals("me", file.phoneId)
        assertTrue(file.phoneName.length < 100)
    }

    @Test
    fun `account with and without a limit`() {
        fun about(quota: String) = """{"user":{"emailAddress":"a@example.com"},"storageQuota":$quota}"""
        assertEquals(DriveAccount("a@example.com", 40), DriveJson.account(about("""{"limit":"100","usage":"60"}""")))
        assertEquals(DriveAccount("a@example.com", 0), DriveJson.account(about("""{"limit":"10","usage":"60"}""")))
        assertEquals(DriveAccount("a@example.com", null), DriveJson.account(about("""{"usage":"60"}""")))
        assertNull(DriveJson.account("{}"))
    }

    @Test
    fun `refusals`() {
        fun reason(text: String) = """{"error":{"errors":[{"reason":"$text"}]}}"""
        assertEquals(DriveError.DRIVE_FULL, DriveJson.error(403, reason("storageQuotaExceeded")))
        assertEquals(DriveError.SERVER, DriveJson.error(403, reason("userRateLimitExceeded")))
        assertEquals(DriveError.ACCESS_LOST, DriveJson.error(403, reason("insufficientPermissions")))
        assertEquals(DriveError.ACCESS_LOST, DriveJson.error(401, "not json"))
        assertEquals(DriveError.NOT_FOUND, DriveJson.error(404, ""))
        assertEquals(DriveError.SERVER, DriveJson.error(503, ""))
        assertEquals(DriveError.BAD_RESPONSE, DriveJson.error(400, ""))
    }
}
