package com.ridecomp.platform.drive

import android.content.Context
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.DriveBackupStore
import com.ridecomp.core.source.Logger
import com.ridecomp.core.util.runCatchingCancellable
import com.ridecomp.platform.security.KeystoreCipher
import java.io.File
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.onStart
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Drive backup state in one file in `noBackupFilesDir`, outside the database so another phone that restores a
 * backup starts fresh (D-283). The backup key in it is sealed with the Android Keystore (D-280). A key that
 * cannot be opened any more is dropped; the rider is then asked for the password again.
 */
class AndroidDriveBackupStore(
    private val context: Context,
    private val dispatchers: DispatcherProvider,
    private val logger: Logger,
) : DriveBackupStore {
    // Resolved on the IO thread: `noBackupFilesDir` creates the folder (STB-01).
    private val file by lazy { File(context.noBackupFilesDir, FILE_NAME) }
    private val cipher = KeystoreCipher(KEY_ALIAS)
    private val mutex = Mutex()
    private val cache = MutableStateFlow<DriveBackupState?>(null)

    override fun observe(): Flow<DriveBackupState> = cache.onStart { get() }.filterNotNull()

    override suspend fun get(): DriveBackupState = mutex.withLock { loaded() }

    override suspend fun update(transform: (DriveBackupState) -> DriveBackupState): DriveBackupState = mutex.withLock {
        val current = loaded()
        val next = transform(current)
        if (next != current) {
            withContext(dispatchers.io) { write(next) }
            cache.value = next
        }
        next
    }

    private suspend fun loaded(): DriveBackupState =
        cache.value ?: withContext(dispatchers.io) { read() }.also { cache.value = it }

    private fun read(): DriveBackupState {
        if (!file.exists()) return DriveBackupState()
        return DriveJson.decodeState(file.readText()) { sealed ->
            runCatchingCancellable { cipher.decrypt(sealed) }.getOrNull().also {
                if (it == null) logger.warn(TAG) { "Backup key unreadable; dropped" }
            }
        } ?: DriveBackupState()
    }

    private fun write(state: DriveBackupState) {
        if (state == DriveBackupState()) {
            file.delete()
            cipher.deleteKey()
            return
        }
        // Write then rename: a crash mid-write never leaves half a file.
        val temp = File(file.parentFile, "$FILE_NAME$TEMP_SUFFIX")
        temp.writeText(DriveJson.encodeState(state, cipher::encrypt))
        check(temp.renameTo(file)) { "Could not store the Drive backup state" }
    }

    private companion object {
        const val FILE_NAME = "drive_backup.json"
        const val TEMP_SUFFIX = ".tmp"
        const val KEY_ALIAS = "ridecomp.drive"
        const val TAG = "DriveBackup"
    }
}
