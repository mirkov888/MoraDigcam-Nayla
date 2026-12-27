package com.ridecomp.core.testing

import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.model.DriveAccount
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.DriveUpload
import com.ridecomp.core.source.DriveAccess
import com.ridecomp.core.source.DriveApi
import com.ridecomp.core.source.DriveAuthorizer
import com.ridecomp.core.source.DriveBackupStore
import com.ridecomp.core.source.DriveConsent
import com.ridecomp.core.util.Outcome
import com.ridecomp.core.util.asFailure
import com.ridecomp.core.util.asSuccess
import java.io.File
import java.security.MessageDigest
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update

public class FakeDriveBackupStore(initial: DriveBackupState = DriveBackupState()) : DriveBackupStore {
    public val state: MutableStateFlow<DriveBackupState> = MutableStateFlow(initial)

    override fun observe(): Flow<DriveBackupState> = state

    override suspend fun get(): DriveBackupState = state.value

    override suspend fun update(transform: (DriveBackupState) -> DriveBackupState): DriveBackupState {
        state.update(transform)
        return state.value
    }
}

/** Hands out "token1", then "token2" after [forget]; like the phone, it repeats a refused token until told. */
public class FakeDriveAuthorizer : DriveAuthorizer {
    public var hasServices: Boolean = true
    public var needsConsent: Boolean = false
    public var given: Int = 1
    public val givenBack: MutableList<String> = mutableListOf()

    override suspend fun isAvailable(): Boolean = hasServices

    override suspend fun access(): DriveAccess = when {
        !hasServices -> DriveAccess.Failed(DriveError.UNAVAILABLE)
        needsConsent -> DriveAccess.NeedsConsent(object : DriveConsent {})
        else -> DriveAccess.Granted("token$given")
    }

    override suspend fun forget(token: String) {
        if (token == "token$given") given++
    }

    override suspend fun giveBack(account: String) {
        givenBack += account
    }
}

/** A Drive in memory. Files show up once their upload finished, as on the real one. */
public class FakeDriveApi : DriveApi {
    public val files: MutableMap<String, DriveBackupFile> = linkedMapOf()
    public val contents: MutableMap<String, ByteArray> = mutableMapOf()
    public val deleted: MutableList<String> = mutableListOf()
    public val sent: MutableList<String> = mutableListOf()
    public var validTokens: Set<String> = setOf("token1", "token2")
    public var freeBytes: Long? = null
    public var email: String = "rider@example.com"
    public var folders: Int = 0

    /** Error of the next sends, one each. */
    public val sendErrors: ArrayDeque<DriveError> = ArrayDeque()

    /** The file arrives but the reply does not. */
    public var isReplyLost: Boolean = false
    public var isDamagedOnTheWay: Boolean = false
    public var deleteError: DriveError? = null
    public var onSend: suspend () -> Unit = {}
    private var ids = 0
    private var clock = 1_000L
    private var open: DriveUpload? = null

    override suspend fun account(token: String): Outcome<DriveAccount, DriveError> =
        checked(token) { DriveAccount(email, freeBytes) }

    override suspend fun newId(token: String): Outcome<String, DriveError> = checked(token) { "file${++ids}" }

    override suspend fun folder(token: String): Outcome<String, DriveError> = checked(token) {
        if (folders == 0) folders = 1
        "folder"
    }

    override suspend fun list(token: String): Outcome<List<DriveBackupFile>, DriveError> =
        checked(token) { files.values.toList() }

    override suspend fun find(token: String, id: String): Outcome<DriveBackupFile?, DriveError> =
        checked(token) { files[id] }

    override suspend fun startUpload(token: String, upload: DriveUpload): Outcome<String, DriveError> = checked(token) {
        open = upload
        "session"
    }

    override suspend fun send(session: String, file: File): Outcome<Unit, DriveError> {
        onSend()
        sendErrors.removeFirstOrNull()?.let { return it.asFailure() }
        val upload = checkNotNull(open)
        val bytes = file.readBytes()
        check(upload.fileId !in files) { "Drive refuses a second file with this id" }
        val hash = MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }
        sent += upload.fileId
        contents[upload.fileId] = bytes
        files[upload.fileId] = DriveBackupFile(
            upload.fileId,
            upload.phoneId,
            upload.phoneName,
            upload.rideCount,
            bytes.size.toLong(),
            if (isDamagedOnTheWay) "damaged" else hash,
            clock++,
        )
        return if (isReplyLost) DriveError.OFFLINE.asFailure() else Unit.asSuccess()
    }

    override suspend fun download(token: String, file: DriveBackupFile, target: File): Outcome<Unit, DriveError> =
        checked(token) { target.writeBytes(contents.getValue(file.id)) }

    override suspend fun delete(token: String, id: String): Outcome<Unit, DriveError> =
        deleteError?.asFailure() ?: checked(token) {
            deleted += id
            files -= id
        }

    private fun <T> checked(token: String, block: () -> T): Outcome<T, DriveError> =
        if (token in validTokens) block().asSuccess() else DriveError.ACCESS_LOST.asFailure()

    public companion object {
        public const val MAX_TRIES: Int = DriveConfig.MAX_RESUMES + 1
    }
}
