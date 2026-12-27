package com.ridecomp.ui.map

import android.content.Context
import java.io.File

/**
 * The picked Mapsforge `.map`/theme files and source choice (stage 3 settings, stage 4 ride map).
 * Same preferences + internal storage the settings picker writes; read-only here.
 */
public object MapsforgeStore {
    private const val PREFS_NAME = "mapsforge_map"
    private const val DIR_NAME = "mapsforge"
    private const val MAP_FILE_NAME = "map.map"
    private const val THEME_FILE_NAME = "theme.xml"
    private const val KEY_SOURCE = "source"
    private const val KEY_THEME_NAME = "theme_name"

    /** True when the rider picked Mapsforge and the copied `.map` file is still there. */
    public fun isRideMapSelected(context: Context): Boolean {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        return prefs.getString(KEY_SOURCE, null) == "MAPSFORGE" && mapFile(context).isFile
    }

    public fun mapFile(context: Context): File = File(File(context.filesDir, DIR_NAME), MAP_FILE_NAME)

    /** The picked render theme, or null for the internal Mapsforge theme. */
    public fun themeFile(context: Context): File? {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val file = File(File(context.filesDir, DIR_NAME), THEME_FILE_NAME)
        return file.takeIf { prefs.getString(KEY_THEME_NAME, null) != null && it.isFile }
    }
}
