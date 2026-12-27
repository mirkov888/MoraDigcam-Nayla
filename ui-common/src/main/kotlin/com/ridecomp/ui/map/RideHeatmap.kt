package com.ridecomp.ui.map

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import kotlinx.collections.immutable.ImmutableList

/**
 * Full-screen map with all rides (T27.1), opened on [focus]; [notes] tell what is (not) shown. Same map and controls as
 * [RouteMapDetailScreen]: no GPS, BLE or wakelock (09 §1).
 */
@Composable
fun RideHeatmapScreen(
    title: String,
    rides: ImmutableList<ImmutableList<MapPoint>>,
    focus: ImmutableList<MapPoint>,
    notes: ImmutableList<String>,
    mapSource: MapSource,
    regionPaths: ImmutableList<String>,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    MapPage(title, notes, mapSource.hasTiles || regionPaths.isNotEmpty(), onBack, modifier) {
        DetailMap(
            lines = DetailLines(heat = rides, focus = focus),
            mapSource = mapSource,
            regionPaths = regionPaths,
            description = title,
            modifier = Modifier.matchParentSize(),
        )
    }
}
