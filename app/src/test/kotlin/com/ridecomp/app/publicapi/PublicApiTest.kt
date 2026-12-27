package com.ridecomp.app.publicapi

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class PublicApiTest {
    @Test
    fun `dashboard target package must be a dotted package name`() {
        assertTrue(isValidPackageName("org.example.dashboard"))
        assertTrue(isValidPackageName("de.dennisguse.opentracks"))
        assertFalse(isValidPackageName("dashboard"))
        assertFalse(isValidPackageName("org.example."))
        assertFalse(isValidPackageName(".org.example"))
        assertFalse(isValidPackageName("org.example-dash"))
        assertFalse(isValidPackageName("org.example/dashboard"))
        assertFalse(isValidPackageName(""))
    }

    @Test
    fun `dashboard target class must be fully qualified, inner classes keep their dollar`() {
        assertTrue(isValidClassName("org.example.dashboard.StatsReceiver"))
        assertTrue(isValidClassName("org.example.dashboard.Outer\$Inner"))
        assertFalse(isValidClassName("StatsReceiver"))
        assertFalse(isValidClassName(".StatsReceiver"))
        assertFalse(isValidClassName("org.example."))
    }

    @Test
    fun `extras keep the OpenTracks names`() {
        assertEquals("TRACK_NAME", PublicApi.EXTRA_TRACK_NAME)
        assertEquals("TRACK_DESCRIPTION", PublicApi.EXTRA_TRACK_DESCRIPTION)
        assertEquals("TRACK_CATEGORY", PublicApi.EXTRA_TRACK_CATEGORY)
        assertEquals("TRACK_ICON", PublicApi.EXTRA_TRACK_ICON)
        assertEquals("STATS_TARGET_PACKAGE", PublicApi.EXTRA_STATS_TARGET_PACKAGE)
        assertEquals("STATS_TARGET_CLASS", PublicApi.EXTRA_STATS_TARGET_CLASS)
    }

    @Test
    fun `a start request without a target sends no dashboard stats`() {
        assertFalse(PublicApiStartRequest().hasStatsTarget)
        assertFalse(PublicApiStartRequest(statsTargetPackage = "org.example.dashboard").hasStatsTarget)
        assertTrue(
            PublicApiStartRequest(
                statsTargetPackage = "org.example.dashboard",
                statsTargetClass = "org.example.dashboard.StatsReceiver",
            ).hasStatsTarget,
        )
    }
}
