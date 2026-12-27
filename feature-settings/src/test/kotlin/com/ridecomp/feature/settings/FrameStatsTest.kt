package com.ridecomp.feature.settings

import com.ridecomp.feature.settings.ui.computeFrameStats
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNull

class FrameStatsTest {
    @Test
    fun `no samples means no stats`() {
        assertNull(computeFrameStats(emptyList()))
    }

    @Test
    fun `percentiles and budget share use nearest rank`() {
        val stats = computeFrameStats((1..100).map { it.toDouble() })!!
        assertEquals(100, stats.samples)
        assertEquals(50.0, stats.p50Ms)
        assertEquals(95.0, stats.p95Ms)
        // 1..8 ms fit the 8.3 ms budget.
        assertEquals(8.0, stats.withinBudgetPercent)
    }

    @Test
    fun `a single fast frame is fully within budget`() {
        val stats = computeFrameStats(listOf(4.0))!!
        assertEquals(4.0, stats.p50Ms)
        assertEquals(4.0, stats.p95Ms)
        assertEquals(100.0, stats.withinBudgetPercent)
    }
}
