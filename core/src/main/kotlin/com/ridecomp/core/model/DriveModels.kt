package com.ridecomp.core.model

import com.ridecomp.core.engine.backup.BackupKey

/** Why a Google Drive action did not work. */
public enum class DriveError {
    OFFLINE,

    /** Access was withdrawn or never given: the rider has to connect again. */
    ACCESS_LOST,

    /** This phone has no Google services. */
    UNAVAILABLE,
    DRIVE_FULL,
    PHONE_FULL,
    DAMAGED_DATABASE,

    /** The file on Drive is not what was sent. */
    CHECKSUM_MISMATCH,
    NOT_FOUND,

    /** Google's servers are busy or failed. */
    SERVER,
    BAD_RESPONSE,
    WRITE_FAILED,
}

/** One finished backup, as shown to the rider. */
public data class DriveBackupInfo(val atMs: Long, val rideCount: Int, val sizeBytes: Long)

/** What a database looked like: [rides] for automatic runs, [all] for "Back up now". */
public data class DriveStamps(val rides: String, val all: String)

/**
 * An upload whose end was not seen yet. Its id was asked from Drive before sending, so a repeated try can
 * never make a second file.
 */
public data class PendingDriveUpload(
    val fileId: String,
    val stamps: DriveStamps,
    val info: DriveBackupInfo,
    val sha256: String,
)

/** Everything this phone remembers about its Drive backups; kept outside the database (D-283). */
public data class DriveBackupState(
    val account: String? = null,
    /** Null until a password was chosen, or when the stored key cannot be read any more. */
    val key: BackupKey? = null,
    /** Marks this phone's files on Drive. */
    val phoneId: String? = null,
    val isAutomatic: Boolean = true,
    val usesMobileData: Boolean = false,
    val last: DriveBackupInfo? = null,
    val lastFileId: String? = null,
    val stamps: DriveStamps? = null,
    val pending: PendingDriveUpload? = null,
    val problem: DriveError? = null,
    /** Since when there are rides that are not on Drive. */
    val unsafeSinceMs: Long? = null,
    val passwordSetAtMs: Long? = null,
    val isPasswordChecked: Boolean = false,
) {
    val isConnected: Boolean get() = account != null
    val isReady: Boolean get() = account != null && key != null && phoneId != null
}

/** A backup file on Drive; only files with RideComp's own marks become one. */
public data class DriveBackupFile(
    val id: String,
    val phoneId: String,
    val phoneName: String,
    val rideCount: Int,
    val sizeBytes: Long,
    val sha256: String?,
    /** Drive's own clock, so a wrong clock on the phone does not change the order. */
    val createdAtMs: Long,
)

/** [freeBytes] is null when the account has no limit. */
public data class DriveAccount(val email: String, val freeBytes: Long?)

/** What is sent along with a new file. */
public data class DriveUpload(
    val fileId: String,
    val folderId: String,
    val fileName: String,
    val phoneId: String,
    val phoneName: String,
    val rideCount: Int,
    val sizeBytes: Long,
)
