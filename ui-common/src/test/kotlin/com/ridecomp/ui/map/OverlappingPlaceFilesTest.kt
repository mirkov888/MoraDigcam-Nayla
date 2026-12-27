package com.ridecomp.ui.map

import com.ridecomp.ui.theme.DarkRideCompColors
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlinx.collections.immutable.persistentListOf

/** The box of a province reaches into its neighbours, so two files can hold the same places (T27.7). */
class OverlappingPlaceFilesTest {
    private val jakarta = PlaceSource("/files/places/dki-jakarta.pmtiles", 106.3, -6.4, 107.0, -5.0)
    private val jawaBarat = PlaceSource("/files/places/jawa-barat.pmtiles", 106.0, -8.0, 109.1, -4.0)
    private val papua = PlaceSource("/files/places/papua.pmtiles", 134.0, -4.0, 141.0, -1.0)

    /** Each layer of the [files], and the corners it starts its left out boxes at. */
    private fun leftOut(vararg files: PlaceSource): Map<String, List<String>> = MapLabelStyle.underRoute(
        MapLabelSources(MapLabelLevel.FULL, persistentListOf(*files)),
        maps = emptyList(),
        DarkRideCompColors.map,
    ).associate { layer ->
        val id = layer.substringAfter("\"id\":\"").substringBefore('"')
        id to BOX.findAll(layer.substringAfter("\"within\"", "")).map { it.groupValues[1] }.toList()
    }

    @Test
    fun `where files overlap only the smallest one names the places`() {
        val expected = mapOf(
            "places_0_other" to listOf("106.3,-6.4"),
            "places_1_other" to emptyList(),
            "places_2_other" to emptyList(),
            "places_0_important" to listOf("106.3,-6.4"),
            "places_1_important" to emptyList(),
            "places_2_important" to emptyList(),
        )

        assertEquals(expected, leftOut(jawaBarat, papua, jakarta))
    }

    @Test
    fun `of two files with the same box one stays complete`() {
        val twins = leftOut(jakarta, jakarta.copy(path = "/files/places/b.pmtiles"))

        assertEquals(listOf(0, 1), twins.filterKeys { it.endsWith("important") }.values.map { it.size }.sorted())
    }

    private companion object {
        val BOX = Regex("""\[\[\[([\d.,-]+)]""")
    }
}
