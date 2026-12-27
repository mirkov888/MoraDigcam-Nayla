package com.ridecomp.feature.ride.ui

import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.FileProvider
import com.ridecomp.core.model.RideMarker
import com.ridecomp.feature.ride.R
import java.io.File

/**
 * Optional photo for a just-dropped marker (stage 2): camera capture into app storage
 * (FileProvider `exports/` folder, no camera permission needed for the intent) or a gallery
 * pick with a persisted read grant. Skipping keeps the marker without a photo; recording
 * is never paused by this dialog.
 */
@Composable
fun MarkerPhotoDialog(marker: RideMarker, onPhoto: (String?) -> Unit) {
    val context = LocalContext.current
    var cameraUri by remember(marker.id) { mutableStateOf<android.net.Uri?>(null) }
    val camera = rememberLauncherForActivityResult(ActivityResultContracts.TakePicture()) { taken ->
        onPhoto(if (taken) cameraUri?.toString() else null)
    }
    val gallery = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
        }
        onPhoto(uri?.toString())
    }
    AlertDialog(
        onDismissRequest = { onPhoto(null) },
        title = { Text(stringResource(R.string.ride_marker_saved)) },
        text = { Text(stringResource(R.string.ride_marker_photo_question)) },
        confirmButton = {
            TextButton(onClick = {
                val directory = File(context.filesDir, "exports").apply { mkdirs() }
                val file = File(directory, "marker-${marker.activityId}-${marker.id}.jpg")
                val uri = FileProvider.getUriForFile(
                    context,
                    context.packageName + ".fileprovider",
                    file,
                )
                cameraUri = uri
                camera.launch(uri)
            }) { Text(stringResource(R.string.ride_marker_camera)) }
        },
        dismissButton = {
            TextButton(onClick = { gallery.launch(arrayOf("image/*")) }) {
                Text(stringResource(R.string.ride_marker_gallery))
            }
        },
    )
}
