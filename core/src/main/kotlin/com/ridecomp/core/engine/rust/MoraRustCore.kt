package com.ridecomp.core.engine.rust

/**
 * Rust ride calculations (rust/mora-ride-core) loaded through JNI.
 * Every wrapper returns null when the native library is absent (JVM tests,
 * local builds without CI) so callers keep their exact Kotlin fallback.
 */
public object MoraRustCore {
    public val isAvailable: Boolean = try {
        System.loadLibrary("mora_ride_core")
        true
    } catch (_: UnsatisfiedLinkError) {
        false
    } catch (_: SecurityException) {
        false
    }

    public fun distanceM(lat1Deg: Double, lon1Deg: Double, lat2Deg: Double, lon2Deg: Double): Double? =
        if (isAvailable) nativeDistanceM(lat1Deg, lon1Deg, lat2Deg, lon2Deg).takeIf { it.isFinite() } else null

    public fun bearingDeg(lat1Deg: Double, lon1Deg: Double, lat2Deg: Double, lon2Deg: Double): Double? =
        if (isAvailable) nativeBearingDeg(lat1Deg, lon1Deg, lat2Deg, lon2Deg).takeIf { it.isFinite() } else null

    public fun averageSpeedMps(distanceM: Double, movingMs: Long): Double? =
        if (isAvailable) nativeAverageSpeedMps(distanceM, movingMs).takeIf { it.isFinite() } else null

    public fun heartRateZone(bpm: Int, hrMax: Int): Int? =
        if (isAvailable) nativeHeartRateZone(bpm, hrMax).takeIf { it > 0 } else null

    public fun powerZone(watts: Int, ftp: Int): Int? =
        if (isAvailable) nativePowerZone(watts, ftp).takeIf { it > 0 } else null

    public fun estimatedPowerW(
        totalMassKg: Double,
        speedMps: Double,
        accelerationMps2: Double,
        gradePercent: Double,
        surface: Int,
        position: Int,
        airDensityKgM3: Double,
    ): Double? = if (isAvailable) {
        nativeEstimatedPowerW(
            totalMassKg, speedMps, accelerationMps2, gradePercent, surface, position, airDensityKgM3,
        ).takeIf { it.isFinite() }
    } else {
        null
    }

    @JvmStatic
    private external fun nativeDistanceM(lat1Deg: Double, lon1Deg: Double, lat2Deg: Double, lon2Deg: Double): Double

    @JvmStatic
    private external fun nativeBearingDeg(lat1Deg: Double, lon1Deg: Double, lat2Deg: Double, lon2Deg: Double): Double

    @JvmStatic
    private external fun nativeAverageSpeedMps(distanceM: Double, movingMs: Long): Double

    @JvmStatic
    private external fun nativeHeartRateZone(bpm: Int, hrMax: Int): Int

    @JvmStatic
    private external fun nativePowerZone(watts: Int, ftp: Int): Int

    @JvmStatic
    private external fun nativeEstimatedPowerW(
        totalMassKg: Double,
        speedMps: Double,
        accelerationMps2: Double,
        gradePercent: Double,
        surface: Int,
        position: Int,
        airDensityKgM3: Double,
    ): Double
}
