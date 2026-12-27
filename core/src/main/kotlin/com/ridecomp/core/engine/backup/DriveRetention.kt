package com.ridecomp.core.engine.backup

import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.model.DriveBackupFile

/** Which backups of this phone may go (DESIGN "Isi dan penyimpanan"). */
public object DriveRetention {
    /**
     * All but the latest ones and the one with the most rides: when many rides were deleted by accident, the
     * full history is still there. Files of other phones are never returned.
     */
    public fun toDelete(files: List<DriveBackupFile>, phoneId: String): List<DriveBackupFile> {
        val mine = files.filter { it.phoneId == phoneId }.sortedByDescending { it.createdAtMs }
        val fullest = mine.maxByOrNull { it.rideCount }
        return mine.drop(DriveConfig.KEEP_LATEST).filter { it != fullest }
    }
}
