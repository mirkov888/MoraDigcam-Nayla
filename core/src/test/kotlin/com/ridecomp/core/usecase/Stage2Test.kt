package com.ridecomp.core.usecase

import com.ridecomp.core.engine.metrics.AltitudeSource
import com.ridecomp.core.engine.metrics.ElevationSnapshot
import com.ridecomp.core.engine.metrics.GeoidCorrection
import com.ridecomp.core.engine.recording.LiveRide
import com.ridecomp.core.engine.recording.RecordingSession
import com.ridecomp.core.engine.recording.RideSetup
import com.ridecomp.core.engine.sensors.CscMeasurement
import com.ridecomp.core.engine.sensors.HeartRateMeasurement
import com.ridecomp.core.engine.sensors.PowerMeasurement
import com.ridecomp.core.engine.sensors.RevolutionData
import com.ridecomp.core.engine.sensors.SensorReading
import com.ridecomp.core.model.LocationFix
import com.ridecomp.core.model.RideMarker
import com.ridecomp.core.model.RideSample
import com.ridecomp.core.model.RideSettings
import com.ridecomp.core.model.RideStatus
import com.ridecomp.core.repository.MarkerRepository
import com.ridecomp.core.repository.NewActivity
import com.ridecomp.core.testing.FakeActivityRepository
import com.ridecomp.core.testing.FakeClock
import com.ridecomp.core.testing.FakeExportFileStore
import com.ridecomp.core.testing.FakeIdGenerator
import com.ridecomp.core.testing.FakeRideNameProvider
import com.ridecomp.core.testing.FakeSettingsRepository
import com.ridecomp.core.testing.RecordingLogger
import com.ridecomp.core.util.getOrNull
import java.time.ZoneOffset
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlinx.coroutines.test.runTest

private class FakeMarkerRepository : MarkerRepository {
    val markers = mutableListOf<RideMarker>()
    override suspend fun add(marker: RideMarker): Long {
        val stored = marker.copy(id = markers.size + 1L)
        markers += stored
        return stored.id
    }
    override suspend fun getForActivity(activityId: Long) = markers.filter { it.activityId == activityId }
    override suspend fun setPhoto(markerId: Long, photoUri: String?) {
        val index = markers.indexOfFirst { it.id == markerId }
        if (index >= 0) markers[index] = markers[index].copy(photoUri = photoUri)
    }
}

class Stage2Test {
    @Test
    fun `marker stores time position distance and photo`() = runTest {
        val markers = FakeMarkerRepository()
        val clock = FakeClock(1_000_000L)
        val live = LiveRide(
            status = RideStatus.RECORDING,
            distanceM = 12_345.0,
            latDeg = -7.8,
            lonDeg = 110.36,
            elevation = ElevationSnapshot(512.0, 0.0, 0.0, null),
        )
        val marker = assertNotNull(AddRideMarkerUseCase(markers, clock)(7L, live))
        assertEquals(1_000_000L, marker.timeMs)
        assertEquals(-7.8, marker.latDeg)
        assertEquals(12_345.0, marker.distanceM)
        SetMarkerPhotoUseCase(markers)(marker.id, "content://photo/1")
        assertEquals("content://photo/1", markers.getForActivity(7L).single().photoUri)
        // No active ride: no marker.
        assertNull(AddRideMarkerUseCase(markers, clock)(null, live))
        assertNull(AddRideMarkerUseCase(markers, clock)(7L, live.copy(status = RideStatus.IDLE)))
    }

    @Test
    fun `geoid correction prefers platform msl and computes undulation`() {
        val fix = LocationFix(
            0, -7.8, 110.36, altitudeM = 540.0, accuracyM = 5.0, speedMps = null, mslAltitudeM = 512.0,
        )
        assertEquals(512.0, GeoidCorrection.bestAltitudeM(fix))
        assertEquals(28.0, GeoidCorrection.undulationM(540.0, 512.0))
        assertEquals(512.0, GeoidCorrection.orthometricM(540.0, 28.0))
        assertNull(GeoidCorrection.undulationM(540.0, null))
        assertEquals(540.0, GeoidCorrection.bestAltitudeM(fix.copy(mslAltitudeM = null)))
    }

    @Test
    fun `auto export publishes gpx kml kmz only when enabled`() = runTest {
        val repository = FakeActivityRepository()
        val store = FakeExportFileStore()
        val id = repository.create(NewActivity("uuid-stage2", "Ride", 1_767_225_600_000L))
        repository.appendSamples(
            id,
            listOf(RideSample(timeMs = 1_767_225_600_000L, latDeg = -7.8, lonDeg = 110.36, distanceM = 0.0)),
        )
        val markers = FakeMarkerRepository()
        markers.add(
            RideMarker(
                activityId = id,
                timeMs = 1_767_225_600_000L,
                latDeg = -7.8,
                lonDeg = 110.36,
                distanceM = 0.0,
                photoUri = "content://p",
            ),
        )
        val published = mutableListOf<String>()
        val publisher = object : AutoExportPublisher {
            override suspend fun publish(file: ExportedFile): Boolean {
                published += file.fileName
                return true
            }
        }
        val gpx = ExportGpxUseCase(repository, store, ZoneOffset.UTC, markers)
        val kml = ExportKmlUseCase(repository, store, ZoneOffset.UTC, markers)
        val off = AutoExportRideUseCase(FakeSettingsRepository(RideSettings()), gpx, kml, publisher)
        assertEquals(0, off(id))
        assertTrue(published.isEmpty())

        val on = AutoExportRideUseCase(
            FakeSettingsRepository(RideSettings(isAutoExportEnabled = true)),
            gpx,
            kml,
            publisher,
        )
        assertEquals(3, on(id))
        assertEquals(3, published.size)
        assertTrue(published.all { it.startsWith("MoraRideCompUltimate_") })
        // Markers ride along in GPX waypoints and KML placemarks.
        val gpxText = store.files.entries.first { it.key.endsWith(".gpx") }.value.decodeToString()
        assertTrue(gpxText.contains("<wpt"))
        assertTrue(gpxText.contains("photo"))
        val kmlText = store.files.entries.first { it.key.endsWith(".kml") }.value.decodeToString()
        assertTrue(kmlText.contains("<Placemark><name>Marker</name>"))
    }

    @Test
    fun `indoor ride drops gps fixes and records ble speed cadence power hr`() = runTest {
        val repository = FakeActivityRepository()
        val session = RecordingSession(repository, FakeIdGenerator(), FakeRideNameProvider(), RecordingLogger())
        val settings = RideSettings(drinkIntervalMin = null, eatIntervalMin = null, isAutoPauseEnabled = false)
        val t0 = 1_767_225_600_000L
        session.start(RideSetup(settings, AltitudeSource.BAROMETER, isGpsEnabled = false), t0)
        val id = assertNotNull(session.activityId)
        var lastSample: RideSample? = null
        for (second in 1..6) {
            val now = t0 + second * 1_000L
            // A stray GPS fix must never enter an indoor ride.
            session.onLocation(LocationFix(now, -7.0, 110.0, 100.0, 5.0, 8.0))
            session.onSensor(SensorReading.HeartRate(HeartRateMeasurement(140, emptyList()), now))
            session.onSensor(
                SensorReading.SpeedCadence(
                    CscMeasurement(
                        RevolutionData(second * 4L, second * 1_024, 1_024),
                        RevolutionData(second * 1L, second * 1_024, 1_024),
                    ),
                    now,
                ),
            )
            session.onSensor(
                SensorReading.Power(PowerMeasurement(200, null, null, RevolutionData(0, 0, 1_024)), now),
            )
            session.tick(now)?.let { output -> output.sample?.let { lastSample = it } }
        }
        val sample = assertNotNull(lastSample)
        assertNull(sample.latDeg)
        assertNull(sample.lonDeg)
        assertEquals(140, sample.heartRateBpm)
        assertNotNull(sample.cadenceRpm)
        assertEquals(200, sample.powerW)
        assertTrue(sample.distanceM > 0.0, "wheel sensor distance expected, was ${sample.distanceM}")
        assertTrue(repository.getSampleCount(id) >= 0)
    }
}
