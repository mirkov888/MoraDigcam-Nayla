package com.ridecomp.core.engine.recording

import com.ridecomp.core.model.LocationFix
import com.ridecomp.core.model.RideSettings
import com.ridecomp.core.model.RideStatus
import kotlin.math.PI
import kotlin.math.sin
import kotlin.test.Test
import kotlin.test.assertEquals

/** A ride on a phone whose GPS reports speed 0 all the time (T27.8). */
class ZeroSpeedRideTest {
    private fun startedRide(isAutoPauseEnabled: Boolean = false) =
        RideSimulator(RideSettings(isAutoPauseEnabled = isAutoPauseEnabled)).apply { action(RideAction.START) }

    /** One fix a second with speed 0; [wanderM] moves only the reported position, by the second. */
    private fun RideSimulator.rideZeroSpeed(
        seconds: Int,
        kmh: Double,
        accuracyM: Double = 5.0,
        isFixAt: (Int) -> Boolean = { true },
        fixDelayMs: (Int) -> Long = { 0 },
        wanderM: (Int) -> Double = { 0.0 },
    ): LiveRide = (1..seconds).map {
        second++
        northM += kmh / 3.6
        val latDeg = -7.0 + (northM + wanderM(it)) * RIDE_SIM_METER_IN_LAT_DEG
        if (isFixAt(it)) {
            recorder.onLocation(LocationFix(nowMs - fixDelayMs(it), latDeg, 110.0, 100.0, accuracyM, 0.0))
        }
        recorder.tick(nowMs).live
    }.last()

    @Test
    fun `the way is counted from the start, with its speed`() {
        val live = startedRide(isAutoPauseEnabled = true).rideZeroSpeed(120, kmh = 20.0)

        assertEquals(119 * 20.0 / 3.6, live.distanceM, 6.0)
        assertEquals(20.0, (live.speedMps ?: 0.0) * 3.6, 1.0)
        assertEquals(RideStatus.RECORDING, live.status)
    }

    @Test
    fun `a less accurate GPS still counts the way`() {
        val live = startedRide(isAutoPauseEnabled = true).rideZeroSpeed(600, kmh = 14.0, accuracyM = 20.0)

        assertEquals(599 * 14.0 / 3.6, live.distanceM, 60.0)
        assertEquals(RideStatus.RECORDING, live.status)
    }

    @Test
    fun `fixes that come late or are missing do not stop the count`() {
        val slow = startedRide().rideZeroSpeed(
            seconds = 600,
            kmh = 20.0,
            accuracyM = 10.0,
            isFixAt = { it % 5 == 0 },
            fixDelayMs = { if (it % 10 == 0) 1 else 0 },
        )
        val gaps = startedRide().rideZeroSpeed(300, kmh = 20.0, isFixAt = { it % 60 !in 50..54 })

        assertEquals(595 * 20.0 / 3.6, slow.distanceM, 30.0)
        assertEquals(299 * 20.0 / 3.6, gaps.distanceM, 30.0)
    }

    @Test
    fun `a stop adds nothing and the way after it is counted once`() {
        val sim = startedRide()
        val before = sim.rideZeroSpeed(60, kmh = 20.0).distanceM

        val stopped = sim.rideZeroSpeed(60, kmh = 0.0).distanceM
        val after = sim.rideZeroSpeed(60, kmh = 20.0).distanceM

        assertEquals(before, stopped, 6.0)
        assertEquals(60 * 20.0 / 3.6, after - stopped, 6.0)
    }

    @Test
    fun `a stop still pauses the ride, and riding on resumes it`() {
        val sim = startedRide(isAutoPauseEnabled = true)
        sim.rideZeroSpeed(60, kmh = 20.0)

        assertEquals(RideStatus.AUTO_PAUSED, sim.rideZeroSpeed(60, kmh = 0.0).status)
        assertEquals(RideStatus.RECORDING, sim.rideZeroSpeed(40, kmh = 20.0).status)
    }

    @Test
    fun `a position that wanders or jumps while standing adds no distance`() {
        val wandering = startedRide().rideZeroSpeed(600, kmh = 0.0) { 10 * sin(it * 2 * PI / 60) }
        val jumped = startedRide().rideZeroSpeed(120, kmh = 0.0) { if (it > 60) 30.0 else 0.0 }
        val spiked = startedRide().rideZeroSpeed(120, kmh = 0.0) { if (it % 7 == 0) 30.0 else 0.0 }
        val inaccurate = startedRide().rideZeroSpeed(600, kmh = 0.0, accuracyM = 25.0) { 30 * sin(it * 2 * PI / 60) }

        assertEquals(listOf(0.0, 0.0, 0.0, 0.0), listOf(wandering, jumped, spiked, inaccurate).map { it.distanceM })
    }

    @Test
    fun `a GPS that reported a real speed keeps its zeros`() {
        val sim = startedRide()
        sim.ride(60, kmh = 20.0)
        val before = sim.live().distanceM

        val after = sim.rideZeroSpeed(600, kmh = 0.0, accuracyM = 15.0) { 24 * sin(it * 2 * PI / 60) }.distanceM

        assertEquals(before, after, 0.01)
    }

    @Test
    fun `after a pause the way counts from the resume, walked or not`() {
        listOf(20.0, 0.0).forEach { pausedKmh ->
            val sim = startedRide()
            sim.rideZeroSpeed(30, kmh = 20.0)
            sim.action(RideAction.PAUSE)
            val paused = sim.rideZeroSpeed(30, kmh = pausedKmh).distanceM
            sim.action(RideAction.RESUME)

            val live = sim.rideZeroSpeed(60, kmh = 20.0)

            assertEquals(60 * 20.0 / 3.6, live.distanceM - paused, 6.0)
        }
    }
}
