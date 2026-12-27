package com.ridecomp.core.engine.recording

import com.ridecomp.core.config.GpsConfig
import com.ridecomp.core.model.BatteryMode
import com.ridecomp.core.model.RideSettings
import kotlin.test.Test
import kotlin.test.assertEquals

/** LongRide mode (stage 4): Saver floor from the start, GPS stays at full 1 Hz accuracy. */
class LongRideModeTest {
    @Test
    fun `long ride starts in saver and gps stays accurate despite planned hours`() {
        val settings = RideSettings(
            drinkIntervalMin = null,
            eatIntervalMin = null,
            longRideHours = 24,
            isLongRideEnabled = true,
        )
        val sim = RideSimulator(settings)
        sim.action(RideAction.START)
        sim.recorder.onBattery(BatteryStatus(100, isCharging = false), sim.nowMs)
        sim.ride(60, kmh = 20.0)
        assertEquals(BatteryMode.SAVER, sim.live().batteryMode)
        assertEquals(GpsConfig.INTERVAL_MS, sim.recorder.desiredGpsIntervalMs(sim.nowMs))
    }

    @Test
    fun `battery floor holds while charging and escalates when low`() {
        val policy = BatteryModePolicy(isSaverEnabled = true, floorMode = BatteryMode.SAVER)
        assertEquals(BatteryMode.SAVER, policy.mode)
        policy.update(BatteryStatus(90, isCharging = true))
        assertEquals(BatteryMode.SAVER, policy.mode)
        policy.update(BatteryStatus(8, isCharging = false))
        assertEquals(BatteryMode.CRITICAL, policy.mode)
    }
}
