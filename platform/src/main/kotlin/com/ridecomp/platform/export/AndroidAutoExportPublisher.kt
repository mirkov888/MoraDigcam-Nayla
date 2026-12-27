package com.ridecomp.platform.export

import android.content.ContentValues
import android.content.Context
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.usecase.AutoExportPublisher
import com.ridecomp.core.usecase.ExportedFile
import com.ridecomp.core.util.runCatchingCancellable
import java.io.File
import kotlinx.coroutines.withContext

/**
 * Auto-export target (stage 2): `Downloads/Mora RideCompUltimate/` through MediaStore on
 * Android 10+ (no storage permission needed), the app-specific external folder before that.
 */
class AndroidAutoExportPublisher(
    private val context: Context,
    private val dispatchers: DispatcherProvider,
) : AutoExportPublisher {
    override suspend fun publish(file: ExportedFile): Boolean = withContext(dispatchers.io) {
        runCatchingCancellable {
            val source = File(file.path)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, file.fileName)
                    put(MediaStore.Downloads.MIME_TYPE, file.format.mimeType)
                    put(
                        MediaStore.Downloads.RELATIVE_PATH,
                        Environment.DIRECTORY_DOWNLOADS + "/" + FOLDER_NAME,
                    )
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = requireNotNull(
                    resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values),
                ) { "MediaStore insert failed" }
                try {
                    val output = requireNotNull(resolver.openOutputStream(uri)) { "Cannot open MediaStore item" }
                    output.use { target -> source.inputStream().use { it.copyTo(target) } }
                    values.clear()
                    values.put(MediaStore.Downloads.IS_PENDING, 0)
                    resolver.update(uri, values, null, null)
                } catch (error: Throwable) {
                    resolver.delete(uri, null, null)
                    throw error
                }
            } else {
                val directory = File(context.getExternalFilesDir(Environment.DIRECTORY_DOWNLOADS), FOLDER_NAME)
                directory.mkdirs()
                source.copyTo(File(directory, file.fileName), overwrite = true)
            }
            true
        }.getOrDefault(false)
    }

    private companion object {
        const val FOLDER_NAME = "Mora RideCompUltimate"
    }
}
