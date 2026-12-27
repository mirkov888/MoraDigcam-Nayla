package com.ridecomp.ui.map

import android.content.Context

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.viewinterop.AndroidView
import com.ridecomp.ui.R
import com.ridecomp.ui.component.MapAttribution
import java.io.File
import org.mapsforge.map.android.graphics.AndroidGraphicFactory
import org.mapsforge.map.android.util.AndroidUtil
import org.mapsforge.map.android.view.MapView
import org.mapsforge.map.layer.renderer.TileRendererLayer
import org.mapsforge.map.reader.MapFile
import org.mapsforge.map.rendertheme.ExternalRenderTheme
import org.mapsforge.map.rendertheme.XmlRenderTheme
import org.mapsforge.map.rendertheme.internal.MapsforgeThemes

/** Zoom when the .map file carries no start zoom of its own. */
private const val MAPSFORGE_DEFAULT_ZOOM = 12

/** Id of the on-disk tile cache Mapsforge keeps for this preview. */
private const val MAPSFORGE_CACHE_ID = "mapsforge-preview"

/** Tile-cache sizing assumes a 1:1 screen ratio, as in the Mapsforge samples. */
private const val MAPSFORGE_SCREEN_RATIO = 1f

/**
 * Optional offline Mapsforge map (`.map` file + optional XML render theme), beside the MapLibre
 * [RouteMap] which stays the map of the ride, route and history screens. A missing theme file
 * falls back to the internal Mapsforge theme; a missing or unreadable [mapFile] reports through
 * [onError] and draws nothing, so the caller can fall back to MapLibre. The MapView is destroyed
 * with the composable (09 §1).
 */
@Composable
fun MapsforgeMapView(
    mapFile: File,
    themeFile: File?,
    description: String,
    modifier: Modifier = Modifier,
    onError: () -> Unit = {},
) {
    val context = LocalContext.current
    val mapView = remember(mapFile, themeFile) {
        createMapsforgeView(context, mapFile, themeFile)
    }
    DisposableEffect(mapView) {
        onDispose { mapView?.destroyAll() }
    }
    LaunchedEffect(mapView) {
        if (mapView == null) onError()
    }
    Box(modifier = modifier.semantics { contentDescription = description }) {
        if (mapView != null) {
            AndroidView(factory = { mapView }, modifier = Modifier.matchParentSize())
            MapAttribution(
                stringResource(R.string.map_attribution_mapsforge),
                Modifier.align(Alignment.BottomStart),
            )
        }
    }
}

@Suppress("TooGenericExceptionCaught") // RULE-EXCEPTION: a bad .map/theme file must fall back, not crash.
private fun createMapsforgeView(
    context: Context,
    mapFile: File,
    themeFile: File?,
): MapView? = try {
    if (!mapFile.isFile) {
        null
    } else {
        AndroidGraphicFactory.createInstance(context.applicationContext)
        val view = MapView(context)
        view.mapScaleBar.isVisible = true
        view.setBuiltInZoomControls(true)
        val tileCache = AndroidUtil.createTileCache(
            context,
            MAPSFORGE_CACHE_ID,
            view.model.displayModel.tileSize,
            MAPSFORGE_SCREEN_RATIO,
            view.model.frameBufferModel.overdrawFactor,
        )
        val mapDataStore = MapFile(mapFile)
        val layer = TileRendererLayer(
            tileCache,
            mapDataStore,
            view.model.mapViewPosition,
            AndroidGraphicFactory.INSTANCE,
        )
        layer.setXmlRenderTheme(renderTheme(themeFile))
        view.layerManager.layers.add(layer)
        view.setCenter(mapDataStore.startPosition() ?: mapDataStore.boundingBox().centerPoint)
        view.setZoomLevel((mapDataStore.startZoomLevel()?.toInt() ?: MAPSFORGE_DEFAULT_ZOOM).toByte())
        view
    }
} catch (_: Exception) {
    null
}

/** The user's XML theme when it is there, else the internal Mapsforge theme. */
private fun renderTheme(themeFile: File?): XmlRenderTheme =
    if (themeFile != null && themeFile.isFile) ExternalRenderTheme(themeFile) else MapsforgeThemes.DEFAULT
