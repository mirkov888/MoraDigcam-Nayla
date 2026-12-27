package com.ridecomp.app.navigation

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import com.ridecomp.core.source.DriveConsent
import com.ridecomp.platform.drive.GoogleDriveConsent

/** Opens Google's own account and permission screen for the Drive backup (Phase 30). */
@Composable
internal fun rememberDriveConsentLauncher(onClosed: (isAccepted: Boolean) -> Unit): (DriveConsent) -> Unit {
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result ->
        onClosed(result.resultCode == Activity.RESULT_OK)
    }
    return { consent ->
        (consent as? GoogleDriveConsent)?.let { launcher.launch(IntentSenderRequest.Builder(it.sender).build()) }
    }
}
