package com.ridecomp.core.engine.geo

import com.ridecomp.core.config.GpsConfig
import com.ridecomp.core.model.LocationFix
import kotlin.math.abs
import kotlin.math.max

/**
 * Finds a receiver that reports speed 0 while the rider moves (D-278). Its zeros are dropped, so speed and distance
 * come from the positions, as on a phone that reports no speed.
 *
 * Moving means: over [GpsConfig.ZERO_SPEED_WINDOW_MS] the position went clearly away, and did so in both halves of
 * that time. A position that wanders, jumps or spikes around a standing rider does not. Once a receiver reported a
 * real speed, its zeros are trusted for the rest of the ride.
 *
 * Stateful, holds only the fixes of that window. Confine to one coroutine (CONC-01).
 */
internal class ZeroSpeedCheck {
    private val zeros = ArrayDeque<LocationFix>()
    private var isWrong = false
    private var hasRealSpeed = false

    /** Where the movement began, only with the fix that revealed it. */
    var movingSince: LocationFix? = null
        private set

    /** [fix], without its speed when that is a wrong 0. */
    fun check(fix: LocationFix): LocationFix {
        val wasWrong = isWrong
        if (fix.speedMps != null && fix.speedMps > 0) hasRealSpeed = true
        isWrong = fix.speedMps == 0.0 && !hasRealSpeed && isMoving(fix)
        movingSince = if (isWrong && !wasWrong) zeros.first() else null
        // After a real speed or a stop only later movement counts.
        if (fix.speedMps != 0.0 || (wasWrong && !isWrong)) zeros.clear()
        if (fix.speedMps == 0.0) zeros.addLast(fix)
        return if (isWrong) fix.copy(speedMps = null) else fix
    }

    private fun isMoving(fix: LocationFix): Boolean {
        dropOld(fix.timeMs)
        val halfwayMs = fix.timeMs - GpsConfig.ZERO_SPEED_WINDOW_MS / 2
        val first = zeros.firstOrNull()?.takeIf { fix.timeMs - it.timeMs >= GpsConfig.ZERO_SPEED_WINDOW_MS }
        val middle = zeros.minByOrNull { abs(it.timeMs - halfwayMs) }
        val clearM = max(GpsConfig.ZERO_SPEED_MIN_MOVE_M, GpsConfig.ZERO_SPEED_ACCURACY_FACTOR * (fix.accuracyM ?: 0.0))
        return first != null &&
            middle != null &&
            distanceM(first, fix) >= clearM &&
            distanceM(first, middle) >= clearM / 2 &&
            distanceM(middle, fix) >= clearM / 2
    }

    /** Keeps one fix from before the window; after a long time without GPS nothing says how the rider got here. */
    private fun dropOld(nowMs: Long) {
        val lastMs = zeros.lastOrNull()?.timeMs ?: return
        if (nowMs - lastMs > GpsConfig.ZERO_SPEED_WINDOW_MS) zeros.clear()
        while (zeros.size > 1 && nowMs - zeros[1].timeMs >= GpsConfig.ZERO_SPEED_WINDOW_MS) zeros.removeFirst()
    }

    private fun distanceM(from: LocationFix, to: LocationFix): Double =
        GeoMath.distanceM(from.latDeg, from.lonDeg, to.latDeg, to.lonDeg)
}
