package com.ridecomp.platform.map

import com.ridecomp.core.engine.map.MapPackKind
import com.ridecomp.core.engine.map.MapRegionIndex
import com.ridecomp.core.engine.map.PlacePack
import com.ridecomp.core.testing.RecordingLogger
import com.ridecomp.core.testing.TestDispatcherProvider
import java.io.File
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertTrue
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runTest

/** The region indexes in the APK, read by the app's own reader (T27.7). */
@OptIn(ExperimentalCoroutinesApi::class)
class ShippedRegionIndexTest {
    private suspend fun shipped(asset: String): MapRegionIndex = AndroidMapRegionIndexSource(
        { File("../app/src/main/assets/$asset").inputStream() },
        TestDispatcherProvider(UnconfinedTestDispatcher()),
        RecordingLogger(),
    ).load().validated()

    @Test
    fun `every province map has its place names`() = runTest {
        val maps = shipped(AndroidMapRegionIndexSource.MAPS_ASSET).regions
        val places = shipped(AndroidMapRegionIndexSource.PLACES_ASSET).regions

        assertEquals(PROVINCES, places.size)
        assertEquals(maps.map { it.id }.toSet(), places.map { it.id.removePrefix(PlacePack.NAME_PREFIX) }.toSet())
        assertTrue(places.all { region -> region.files.single().kind == MapPackKind.PLACES })
    }

    private companion object {
        const val PROVINCES = 38
    }
}
