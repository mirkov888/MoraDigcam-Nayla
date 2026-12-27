package com.ridecomp.core.source

import com.ridecomp.core.model.DriveAccount
import com.ridecomp.core.model.DriveBackupFile
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.DriveUpload
import com.ridecomp.core.util.Outcome
import java.io.File
import kotlinx.coroutines.flow.Flow

/** Google's permission screen, ready to be opened by the app; its content is the platform's business. */
public interface DriveConsent

public sealed interface DriveAccess {
    /** [token] stays in memory and is never logged. */
    public class Granted(public val token: String) : DriveAccess

    public class NeedsConsent(public val consent: DriveConsent) : DriveAccess

    public data class Failed(val error: DriveError) : DriveAccess
}

/** Access to the rider's Drive through Google's own screens. */
public interface DriveAuthorizer {
    /** False on phones without Google services. */
    public suspend fun isAvailable(): Boolean

    public suspend fun access(): DriveAccess

    /** Google refused [token]: the phone would hand out the same one again until it is dropped. */
    public suspend fun forget(token: String)

    /** Gives the permission back, so another account can be chosen later. Best effort. */
    public suspend fun giveBack(account: String)
}

/** Google Drive over HTTPS (SEC-NET-*). Replies are untrusted and validated. */
public interface DriveApi {
    public suspend fun account(token: String): Outcome<DriveAccount, DriveError>

    /** An id for a file that does not exist yet. */
    public suspend fun newId(token: String): Outcome<String, DriveError>

    /** RideComp's oldest backup folder, made when there is none. */
    public suspend fun folder(token: String): Outcome<String, DriveError>

    public suspend fun list(token: String): Outcome<List<DriveBackupFile>, DriveError>

    /** Null when Drive has no usable file with this id. */
    public suspend fun find(token: String, id: String): Outcome<DriveBackupFile?, DriveError>

    /** Opens an upload and returns its address, valid for this upload only. */
    public suspend fun startUpload(token: String, upload: DriveUpload): Outcome<String, DriveError>

    /** Sends [file], or the rest of it when part has arrived already. */
    public suspend fun send(session: String, file: File): Outcome<Unit, DriveError>

    public suspend fun download(token: String, file: DriveBackupFile, target: File): Outcome<Unit, DriveError>

    public suspend fun delete(token: String, id: String): Outcome<Unit, DriveError>
}

/** Encrypted store of [DriveBackupState] on this phone. Single instance. */
public interface DriveBackupStore {
    public fun observe(): Flow<DriveBackupState>

    public suspend fun get(): DriveBackupState

    /** Read-modify-write under one lock; returns the stored value. */
    public suspend fun update(transform: (DriveBackupState) -> DriveBackupState): DriveBackupState
}
