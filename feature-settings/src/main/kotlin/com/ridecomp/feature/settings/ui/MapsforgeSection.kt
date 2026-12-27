package com.ridecomp.feature.settings.ui

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ridecomp.feature.settings.R
import com.ridecomp.ui.component.BigButton
import com.ridecomp.ui.component.BigButtonSize
import com.ridecomp.ui.component.BigButtonStyle
import com.ridecomp.ui.component.Choice
import com.ridecomp.ui.component.ChoiceChips
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.map.LocalMapIoContext
import com.ridecomp.ui.map.MapsforgeMapView
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import java.io.File
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/** Which offline map source the rider picked; MapLibre stays the default everywhere. */
private enum class MapSourceChoice { MAPLIBRE, MAPSFORGE }

/** .map and render-theme XML have no registered MIME type: any file, validated by opening it. */
private val MAPSFORGE_MIME_TYPES = arrayOf("application/octet-stream", "text/xml", "application/xml", "*/*")

private val MAPSFORGE_PREVIEW_HEIGHT = 320.dp

/**
 * Optional Mapsforge offline map (`.map` + custom XML render theme), beside the MapLibre maps
 * above. Picked files are copied into internal storage and remembered in preferences, so the
 * choice survives restarts without a storage permission. The preview below is the Mapsforge
 * renderer itself; when the file is missing or unreadable it says so and MapLibre stays in use.
 * Ride, route and history maps are unchanged.
 */
@Composable
internal fun MapsforgeSection() {
    val context = LocalContext.current
    val prefs = remember { MapsforgePrefs(context) }
    val scope = rememberCoroutineScope()
    val io = LocalMapIoContext.current
    var source by remember { mutableStateOf(prefs.source()) }
    var mapName by remember { mutableStateOf(prefs.mapName()) }
    var themeName by remember { mutableStateOf(prefs.themeName()) }
    var isCopying by remember { mutableStateOf(false) }
    var hasError by remember { mutableStateOf(false) }

    fun copyPicked(uri: Uri, isTheme: Boolean) {
        isCopying = true
        hasError = false
        scope.launch {
            val name = withContext(io) { prefs.copyIn(context, uri, isTheme) }
            isCopying = false
            if (name == null) {
                hasError = true
            } else if (isTheme) {
                themeName = name
            } else {
                mapName = name
            }
        }
    }

    val mapPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { copyPicked(it, isTheme = false) }
    }
    val themePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        uri?.let { copyPicked(it, isTheme = true) }
    }

    SectionHeader(stringResource(R.string.mapsforge_header), horizontalPadding = RideCompDimens.none)
    RideCompCard {
        Column(verticalArrangement = Arrangement.spacedBy(RideCompDimens.spacingS)) {
            Text(
                text = stringResource(R.string.mapsforge_hint),
                style = RideCompTheme.typography.caption,
                color = RideCompTheme.colors.textSecondary,
            )
            ChoiceChips(
                label = stringResource(R.string.mapsforge_source_label),
                choices = listOf(
                    Choice(MapSourceChoice.MAPLIBRE, stringResource(R.string.mapsforge_source_maplibre)),
                    Choice(MapSourceChoice.MAPSFORGE, stringResource(R.string.mapsforge_source_mapsforge)),
                ).toImmutableList(),
                selected = source,
                onSelect = {
                    source = it
                    hasError = false
                    prefs.saveSource(it)
                },
                horizontalPadding = RideCompDimens.none,
                columns = MapSourceChoice.entries.size,
            )
            Text(
                text = mapName?.let { stringResource(R.string.mapsforge_map_file, it) }
                    ?: stringResource(R.string.mapsforge_no_map_file),
                style = RideCompTheme.typography.caption,
                color = RideCompTheme.colors.textSecondary,
            )
            BigButton(
                text = stringResource(
                    if (isCopying) R.string.mapsforge_copying else R.string.mapsforge_pick_map,
                ),
                onClick = { mapPicker.launch(MAPSFORGE_MIME_TYPES) },
                isEnabled = !isCopying,
                style = BigButtonStyle.SECONDARY,
                size = BigButtonSize.SECONDARY,
            )
            Text(
                text = themeName?.let { stringResource(R.string.mapsforge_theme_file, it) }
                    ?: stringResource(R.string.mapsforge_no_theme_file),
                style = RideCompTheme.typography.caption,
                color = RideCompTheme.colors.textSecondary,
            )
            BigButton(
                text = stringResource(R.string.mapsforge_pick_theme),
                onClick = { themePicker.launch(MAPSFORGE_MIME_TYPES) },
                isEnabled = !isCopying,
                style = BigButtonStyle.SECONDARY,
                size = BigButtonSize.SECONDARY,
            )
            if (themeName != null) {
                BigButton(
                    text = stringResource(R.string.mapsforge_remove_theme),
                    onClick = {
                        prefs.removeTheme()
                        themeName = null
                        hasError = false
                    },
                    isEnabled = !isCopying,
                    style = BigButtonStyle.SECONDARY,
                    size = BigButtonSize.SECONDARY,
                )
            }
            if (source == MapSourceChoice.MAPSFORGE) {
                MapsforgePreview(prefs, mapName, themeName, hasError) { hasError = true }
            }
        }
    }
}

/** The real Mapsforge renderer, or the honest fallback note when it cannot open the file. */
@Composable
private fun MapsforgePreview(
    prefs: MapsforgePrefs,
    mapName: String?,
    themeName: String?,
    hasError: Boolean,
    onError: () -> Unit,
) {
    val mapFile = prefs.mapFile()
    if (hasError || mapName == null || !mapFile.isFile) {
        Text(
            text = stringResource(R.string.mapsforge_fallback),
            style = RideCompTheme.typography.caption,
            color = RideCompTheme.colors.warnText,
        )
        return
    }
    MapsforgeMapView(
        mapFile = mapFile,
        themeFile = prefs.themeFile().takeIf { themeName != null },
        description = stringResource(R.string.mapsforge_preview_description),
        modifier = Modifier
            .fillMaxWidth()
            .height(MAPSFORGE_PREVIEW_HEIGHT),
        onError = onError,
    )
}

/**
 * The picked Mapsforge files and source choice, in preferences + internal storage. Self-contained
 * on purpose: this optional module does not touch the settings repository or its backup format.
 */
private class MapsforgePrefs(context: Context) {
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val dir = File(context.filesDir, DIR_NAME)

    fun source(): MapSourceChoice =
        if (prefs.getString(KEY_SOURCE, null) == MapSourceChoice.MAPSFORGE.name) {
            MapSourceChoice.MAPSFORGE
        } else {
            MapSourceChoice.MAPLIBRE
        }

    fun saveSource(source: MapSourceChoice) {
        prefs.edit().putString(KEY_SOURCE, source.name).apply()
    }

    fun mapName(): String? = prefs.getString(KEY_MAP_NAME, null)?.takeIf { mapFile().isFile }

    fun themeName(): String? = prefs.getString(KEY_THEME_NAME, null)?.takeIf { themeFile().isFile }

    fun mapFile(): File = File(dir, MAP_FILE_NAME)

    fun themeFile(): File = File(dir, THEME_FILE_NAME)

    fun removeTheme() {
        themeFile().delete()
        prefs.edit().remove(KEY_THEME_NAME).apply()
    }

    /** Copies [uri] over the stored map/theme file; the display name, or null when unreadable. */
    @Suppress("TooGenericExceptionCaught") // RULE-EXCEPTION: any picker/provider failure is one honest error.
    fun copyIn(context: Context, uri: Uri, isTheme: Boolean): String? = try {
        dir.mkdirs()
        val target = if (isTheme) themeFile() else mapFile()
        val temp = File(dir, target.name + TEMP_SUFFIX)
        val input = context.contentResolver.openInputStream(uri)
        if (input == null) {
            null
        } else {
            input.use { stream -> temp.outputStream().use { stream.copyTo(it) } }
            if (temp.length() == 0L || !temp.renameTo(target)) {
                temp.delete()
                null
            } else {
                val name = displayName(context, uri)
                prefs.edit().putString(if (isTheme) KEY_THEME_NAME else KEY_MAP_NAME, name).apply()
                name
            }
        }
    } catch (_: Exception) {
        null
    }

    private fun displayName(context: Context, uri: Uri): String {
        val fromProvider = context.contentResolver
            .query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
        return fromProvider?.takeIf { it.isNotBlank() } ?: uri.lastPathSegment ?: FALLBACK_NAME
    }

    private companion object {
        const val PREFS_NAME = "mapsforge_map"
        const val DIR_NAME = "mapsforge"
        const val MAP_FILE_NAME = "map.map"
        const val THEME_FILE_NAME = "theme.xml"
        const val TEMP_SUFFIX = ".tmp"
        const val FALLBACK_NAME = "mapsforge"
        const val KEY_SOURCE = "source"
        const val KEY_MAP_NAME = "map_name"
        const val KEY_THEME_NAME = "theme_name"
    }
}
