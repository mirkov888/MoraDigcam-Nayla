package com.ridecomp.core.usecase

import com.ridecomp.core.engine.backup.BackupCrypto
import com.ridecomp.core.engine.backup.PasswordProblem
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveBackupInfo
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.testing.FakeClock
import com.ridecomp.core.testing.FakeDriveApi
import com.ridecomp.core.testing.FakeDriveAuthorizer
import com.ridecomp.core.testing.FakeDriveBackupStore
import com.ridecomp.core.testing.FakeIdGenerator
import com.ridecomp.core.testing.TestDispatcherProvider
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertIs
import kotlin.test.assertNotEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.TestScope
import kotlinx.coroutines.test.runTest

class DriveConnectUseCasesTest {
    private val authorizer = FakeDriveAuthorizer()
    private val api = FakeDriveApi()
    private val store = FakeDriveBackupStore()
    private val clock = FakeClock()
    private val connect = ConnectDriveUseCase(authorizer, DriveCalls(authorizer, api), store, FakeIdGenerator())

    private fun TestScope.dispatchers() = TestDispatcherProvider(StandardTestDispatcher(testScheduler))

    @Test
    fun `connecting shows the backups that are there, newest first`() = runTest {
        listOf(1L, 3L, 2L).forEach { api.files["f$it"] = DriveBackupFile("f$it", "old", "Old phone", 1, 1, null, it) }

        val result = assertIs<DriveConnectResult.Connected>(connect())

        assertEquals(listOf("f3", "f2", "f1"), result.backups.map { it.id })
        assertEquals(api.email, store.state.value.account)
        assertNotNull(store.state.value.phoneId)
        assertFalse(store.state.value.isReady)
    }

    @Test
    fun `Google's screen comes first, also when the phone still holds a refused token`() = runTest {
        authorizer.needsConsent = true
        assertIs<DriveConnectResult.NeedsConsent>(connect())

        authorizer.needsConsent = false
        api.validTokens = setOf("token2")
        assertIs<DriveConnectResult.Connected>(connect())

        authorizer.hasServices = false
        assertEquals(DriveConnectResult.Failed(DriveError.UNAVAILABLE), connect())
    }

    @Test
    fun `another account starts without the facts of the first`() = runTest {
        connect()
        store.update { it.copy(last = DriveBackupInfo(1, 1, 1)) }
        connect()
        assertNotNull(store.state.value.last)

        api.email = "other@example.com"
        connect()

        assertNull(store.state.value.last)
    }

    @Test
    fun `only the key is kept, and a changed password makes a new one`() = runTest {
        connect()
        val set = SetDrivePasswordUseCase(store, clock, dispatchers())
        assertEquals(PasswordProblem.TOO_EASY, set("1234567890".toCharArray()))
        assertNull(store.state.value.key)

        val password = "sepeda biru 7".toCharArray()
        assertNull(set(password))

        assertTrue(password.all { it == '\u0000' })
        val first = assertNotNull(store.state.value.key)
        assertTrue(BackupCrypto.matches("sepeda biru 7".toCharArray(), first))
        assertNull(set("kopi tanpa gula".toCharArray()))
        assertNotEquals(first, store.state.value.key)
    }

    @Test
    fun `the right password ends the question`() = runTest {
        connect()
        SetDrivePasswordUseCase(store, clock, dispatchers())("sepeda biru 7".toCharArray())
        val check = CheckDrivePasswordUseCase(store, dispatchers())

        assertFalse(check("sepeda merah 7".toCharArray()))
        assertFalse(store.state.value.isPasswordChecked)
        assertTrue(check("sepeda biru 7".toCharArray()))
        assertTrue(store.state.value.isPasswordChecked)
    }

    @Test
    fun `disconnecting empties the phone and leaves Drive alone`() = runTest {
        api.files["f"] = DriveBackupFile("f", "me", "Phone", 1, 1, null, 1)
        connect()

        DisconnectDriveUseCase(authorizer, store)()

        assertEquals(DriveBackupState(), store.state.value)
        assertEquals(listOf(api.email), authorizer.givenBack)
        assertEquals(setOf("f"), api.files.keys)
    }
}
