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
import org.mapsforge.core.graphics.Style
import org.mapsforge.core.model.LatLong
import org.mapsforge.map.layer.overlay.Circle
import org.mapsforge.map.layer.overlay.Polyline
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
    /** Ride map (stage 4): live position to follow, null keeps the file's start position. */
    centerLatDeg: Double? = null,
    centerLonDeg: Double? = null,
    /** Ridden line as (lat, lon) pairs, drawn over the offline map. */
    trail: List<Pair<Double, Double>> = emptyList(),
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
    // Follow the rider and redraw the ridden line; overlays are rebuilt only when they change.
    LaunchedEffect(mapView, centerLatDeg, centerLonDeg, trail) {
        val view = mapView ?: return@LaunchedEffect
        updateRideOverlays(view, centerLatDeg, centerLonDeg, trail)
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

/** Trail + position overlays for the ride map; replaced wholesale, cheap at 1 Hz. */
private fun updateRideOverlays(
    view: MapView,
    centerLatDeg: Double?,
    centerLonDeg: Double?,
    trail: List<Pair<Double, Double>>,
) {
    val layers = view.layerManager.layers
    // Drop previous overlays (everything after the tile renderer layer at index 0).
    while (layers.size() > 1) layers.remove(layers.size() - 1)
    if (trail.size >= 2) {
        val paint = AndroidGraphicFactory.INSTANCE.createPaint().apply {
            setColor(android.graphics.Color.rgb(176, 18, 92))
            setStrokeWidth(6f)
            setStyle(Style.STROKE)
        }
        val line = Polyline(paint, AndroidGraphicFactory.INSTANCE)
        line.latLongs.addAll(trail.map { LatLong(it.first, it.second) })
        layers.add(line)
    }
    if (centerLatDeg != null && centerLonDeg != null) {
        val center = LatLong(centerLatDeg, centerLonDeg)
        val fill = AndroidGraphicFactory.INSTANCE.createPaint().apply {
            setColor(android.graphics.Color.rgb(255, 126, 182))
            setStyle(Style.FILL)
        }
        val stroke = AndroidGraphicFactory.INSTANCE.createPaint().apply {
            setColor(android.graphics.Color.WHITE)
            setStrokeWidth(3f)
            setStyle(Style.STROKE)
        }
        layers.add(Circle(center, 12f, fill, stroke))
        view.setCenter(center)
    }
    view.layerManager.redrawLayers()
}
