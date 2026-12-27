package com.ridecomp.core.engine.metrics

import com.ridecomp.core.model.LocationFix

/**
 * Orthometric (mean-sea-level) altitude correction, stage 2.
 *
 * Android GPS altitude is ellipsoidal (WGS84); the height riders expect is orthometric:
 * `H = h - N`, with `N` the geoid undulation (EGM2008). This app does NOT bundle an
 * EGM2008 grid and does not claim grid accuracy. Instead it uses the platform MSL altitude
 * (Android 14+ `Location.getMslAltitudeMeters`, itself EGM2008-based where the chipset
 * provides it) when present; the implied undulation `N = h - H` then calibrates the
 * barometer offset once, so barometric altitude is orthometric for the rest of the ride.
 * Without platform MSL the ellipsoidal altitude is used unchanged (documented limitation:
 * absolute altitude can then be off by the local undulation, tens of metres; ascent/descent
 * from the barometer are unaffected because they are relative).
 */
public object GeoidCorrection {
    /** Orthometric altitude from ellipsoidal [ellipsoidalM] and undulation [undulationM]. */
    public fun orthometricM(ellipsoidalM: Double, undulationM: Double): Double =
        ellipsoidalM - undulationM

    /** Implied undulation when both heights are known, else null. */
    public fun undulationM(ellipsoidalM: Double?, mslM: Double?): Double? =
        if (ellipsoidalM != null && mslM != null && ellipsoidalM.isFinite() && mslM.isFinite()) {
            ellipsoidalM - mslM
        } else {
            null
        }

    /** Best absolute altitude of a fix: platform MSL (EGM2008-based) first, else ellipsoidal. */
    public fun bestAltitudeM(fix: LocationFix?): Double? =
        fix?.mslAltitudeM?.takeIf { it.isFinite() } ?: fix?.altitudeM
}
