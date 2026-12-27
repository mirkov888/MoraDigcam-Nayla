package com.ridecomp.app.publicapi

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import com.ridecomp.core.engine.recording.LiveRide
import com.ridecomp.core.model.RideStatus
import com.ridecomp.core.repository.ActivityRepository
import com.ridecomp.core.repository.SettingsRepository
import com.ridecomp.core.source.Clock
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.Logger
import com.ridecomp.core.source.RideController
import com.ridecomp.core.util.runCatchingCancellable
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Dashboard half of the Public API: while a ride runs, sends the live stats about once a second
 * as an explicit broadcast to the receiver named by `STATS_TARGET_PACKAGE`/`STATS_TARGET_CLASS`
 * in the [StartRecording] intent. A broadcast (not `startService`/`startActivity`) so a dashboard
 * never pops up or has to go foreground every second; the target declares an exported receiver
 * for [PublicApi.ACTION_DASHBOARD_STATS]. Note this is an extras protocol, not OpenTracks'
 * content-provider URI dashboard, so OSMDashboard itself will not consume it as-is.
 *
 * Extras (nullable values are omitted, check `hasExtra`): `status` (IDLE/RECORDING/PAUSED/
 * AUTO_PAUSED/FINISHED), `is_recording`, `activity_id`, `started_at_ms`, `timestamp_ms`,
 * `distance_m`, `speed_mps`, `avg_speed_mps`, `max_speed_mps`, `elapsed_ms`, `moving_ms`,
 * `heart_rate_bpm`, `cadence_rpm`, `power_w` (measured only, never the estimate), `latitude`,
 * `longitude`, `altitude_m`, plus the echoed `TRACK_NAME`/`TRACK_DESCRIPTION`/`TRACK_CATEGORY`/
 * `TRACK_ICON` when given. Uppercase aliases (`DISTANCE_M`, `SPEED_MPS`, `ELAPSED_MS`,
 * `HEART_RATE_BPM`, `CADENCE_RPM`, `POWER_W`, `LATITUDE`, `LONGITUDE`, `STATUS`, `TRACK_ID`)
 * carry the same values.
 *
 * One target at a time: a new [StartRecording] with a target replaces the old one. Sending stops
 * after one final intent when the ride reaches FINISHED/IDLE, when the rider turns the Public
 * API off, or when no ride ever starts. Nothing is sent while the API is disabled.
 */
class DashboardStatsBroadcaster(
    private val context: Context,
    private val controller: RideController,
    private val settings: SettingsRepository,
    private val activities: ActivityRepository,
    dispatchers: DispatcherProvider,
    private val clock: Clock,
    private val logger: Logger,
) {
    private val scope = CoroutineScope(SupervisorJob() + dispatchers.default)
    private var job: Job? = null

    /**
     * After [StartRecording] started (or found) a ride: applies [PublicApiStartRequest.trackName]
     * to the new ride when [applyTrackName] (never renames a ride that was already running) and
     * starts the 1 s stats loop when a dashboard target was given. Runs in this broadcaster's own
     * scope, so the invisible API activity can finish immediately.
     */
    @Synchronized
    fun onRecordingStarted(request: PublicApiStartRequest, applyTrackName: Boolean) {
        job?.cancel()
        job = scope.launch {
            if (applyTrackName) applyMetadata(request)
            if (request.hasStatsTarget) sendLoop(request)
        }
    }

    /** Stops sending at once (e.g. [StopRecording] with no ride, or the API was switched off). */
    @Synchronized
    fun stop() {
        job?.cancel()
        job = null
    }

    /** Waits for the recording service to create the ride, then persists name + metadata (stage 4). */
    private suspend fun applyMetadata(request: PublicApiStartRequest) {
        if (request.trackName == null && request.trackDescription == null &&
            request.trackCategory == null && request.trackIcon == null
        ) {
            return
        }
        val activityId = withTimeoutOrNull(START_TIMEOUT_MS) {
            controller.activeActivityId.first { it != null }
        } ?: run {
            logger.warn(TAG) { "Public API: ride did not start, track name not applied" }
            return
        }
        runCatchingCancellable {
            request.trackName?.let { activities.rename(activityId, it) }
            activities.setPublicApiMetadata(
                activityId,
                request.trackDescription,
                request.trackCategory,
                request.trackIcon,
            )
        }
            .onFailure { logger.warn(TAG, it) { "Public API: renaming the ride failed" } }
    }

    private suspend fun sendLoop(request: PublicApiStartRequest) {
        val targetPackage = request.statsTargetPackage ?: return
        val targetClass = request.statsTargetClass ?: return
        if (targetPackage == context.packageName) {
            logger.warn(TAG) { "Public API: dashboard target is this app, ignored" }
            return
        }
        var sawRide = controller.liveRide.value.status != RideStatus.IDLE
        var waitedMs = 0L
        while (true) {
            if (!isApiEnabled()) {
                logger.info(TAG) { "Public API switched off, dashboard stats stopped" }
                return
            }
            val live = controller.liveRide.value
            if (live.status != RideStatus.IDLE) sawRide = true
            if (!sawRide && waitedMs >= START_TIMEOUT_MS) {
                logger.warn(TAG) { "Public API: no ride started, dashboard stats stopped" }
                return
            }
            if (sawRide) {
                sendStats(targetPackage, targetClass, request, live)
                if (live.status == RideStatus.FINISHED || live.status == RideStatus.IDLE) return
            }
            delay(INTERVAL_MS)
            waitedMs += INTERVAL_MS
        }
    }

    private suspend fun isApiEnabled(): Boolean =
        runCatchingCancellable { settings.getRideSettings().isPublicApiEnabled }
            .onFailure { logger.warn(TAG, it) { "Public API: reading settings failed, stats stopped" } }
            .getOrDefault(false)

    private fun sendStats(targetPackage: String, targetClass: String, request: PublicApiStartRequest, live: LiveRide) {
        val intent = Intent(PublicApi.ACTION_DASHBOARD_STATS)
            .setComponent(ComponentName(targetPackage, targetClass))
            .setPackage(targetPackage)
            .addFlags(Intent.FLAG_INCLUDE_STOPPED_PACKAGES)
        putStats(intent, request, live)
        runCatching { context.sendBroadcast(intent) }
            .onFailure { logger.warn(TAG, it) { "Public API: sending dashboard stats failed" } }
    }

    private fun putStats(intent: Intent, request: PublicApiStartRequest, live: LiveRide) {
        intent.putExtra(EXTRA_STATUS, live.status.name)
        intent.putExtra(EXTRA_STATUS_ALIAS, live.status.name)
        intent.putExtra(EXTRA_IS_RECORDING, live.status == RideStatus.RECORDING)
        intent.putExtra(EXTRA_TIMESTAMP_MS, clock.nowMs())
        intent.putExtra(EXTRA_DISTANCE_M, live.distanceM)
        intent.putExtra(EXTRA_DISTANCE_M_ALIAS, live.distanceM)
        intent.putExtra(EXTRA_AVG_SPEED_MPS, live.avgSpeedMps)
        intent.putExtra(EXTRA_MAX_SPEED_MPS, live.maxSpeedMps)
        intent.putExtra(EXTRA_ELAPSED_MS, live.elapsedMs)
        intent.putExtra(EXTRA_ELAPSED_MS_ALIAS, live.elapsedMs)
        intent.putExtra(EXTRA_MOVING_MS, live.movingMs)
        intent.putNullable(EXTRA_ACTIVITY_ID, EXTRA_TRACK_ID_ALIAS, controller.activeActivityId.value)
        intent.putNullable(EXTRA_STARTED_AT_MS, null, live.startedAtMs)
        intent.putNullable(EXTRA_SPEED_MPS, EXTRA_SPEED_MPS_ALIAS, live.speedMps)
        intent.putNullable(EXTRA_HEART_RATE_BPM, EXTRA_HEART_RATE_BPM_ALIAS, live.sensors.heartRateBpm)
        intent.putNullable(EXTRA_CADENCE_RPM, EXTRA_CADENCE_RPM_ALIAS, live.sensors.cadenceRpm)
        intent.putNullable(EXTRA_POWER_W, EXTRA_POWER_W_ALIAS, live.sensors.powerW)
        intent.putNullable(EXTRA_LATITUDE, EXTRA_LATITUDE_ALIAS, live.latDeg)
        intent.putNullable(EXTRA_LONGITUDE, EXTRA_LONGITUDE_ALIAS, live.lonDeg)
        intent.putNullable(EXTRA_ALTITUDE_M, null, live.elevation.altitudeM)
        request.trackName?.let { intent.putExtra(PublicApi.EXTRA_TRACK_NAME, it) }
        request.trackDescription?.let { intent.putExtra(PublicApi.EXTRA_TRACK_DESCRIPTION, it) }
        request.trackCategory?.let { intent.putExtra(PublicApi.EXTRA_TRACK_CATEGORY, it) }
        request.trackIcon?.let { intent.putExtra(PublicApi.EXTRA_TRACK_ICON, it) }
    }

    /** Nullable stats are omitted entirely (receiver checks `hasExtra`), never sent as a sentinel. */
    private fun Intent.putNullable(key: String, alias: String?, value: Double?) {
        value?.let { putExtra(key, it); alias?.let { a -> putExtra(a, it) } }
    }

    private fun Intent.putNullable(key: String, alias: String?, value: Int?) {
        value?.let { putExtra(key, it); alias?.let { a -> putExtra(a, it) } }
    }

    private fun Intent.putNullable(key: String, alias: String?, value: Long?) {
        value?.let { putExtra(key, it); alias?.let { a -> putExtra(a, it) } }
    }

    companion object {
        private const val TAG = "PublicApiDashboard"

        /** Stats cadence; the live state itself refreshes at most once a second. */
        const val INTERVAL_MS = 1_000L

        /** How long to wait for a just-started ride to appear before giving up. */
        const val START_TIMEOUT_MS = 15_000L

        const val EXTRA_STATUS = "status"
        const val EXTRA_STATUS_ALIAS = "STATUS"
        const val EXTRA_IS_RECORDING = "is_recording"
        const val EXTRA_ACTIVITY_ID = "activity_id"
        const val EXTRA_TRACK_ID_ALIAS = "TRACK_ID"
        const val EXTRA_STARTED_AT_MS = "started_at_ms"
        const val EXTRA_TIMESTAMP_MS = "timestamp_ms"
        const val EXTRA_DISTANCE_M = "distance_m"
        const val EXTRA_DISTANCE_M_ALIAS = "DISTANCE_M"
        const val EXTRA_SPEED_MPS = "speed_mps"
        const val EXTRA_SPEED_MPS_ALIAS = "SPEED_MPS"
        const val EXTRA_AVG_SPEED_MPS = "avg_speed_mps"
        const val EXTRA_MAX_SPEED_MPS = "max_speed_mps"
        const val EXTRA_ELAPSED_MS = "elapsed_ms"
        const val EXTRA_ELAPSED_MS_ALIAS = "ELAPSED_MS"
        const val EXTRA_MOVING_MS = "moving_ms"
        const val EXTRA_HEART_RATE_BPM = "heart_rate_bpm"
        const val EXTRA_HEART_RATE_BPM_ALIAS = "HEART_RATE_BPM"
        const val EXTRA_CADENCE_RPM = "cadence_rpm"
        const val EXTRA_CADENCE_RPM_ALIAS = "CADENCE_RPM"
        const val EXTRA_POWER_W = "power_w"
        const val EXTRA_POWER_W_ALIAS = "POWER_W"
        const val EXTRA_LATITUDE = "latitude"
        const val EXTRA_LATITUDE_ALIAS = "LATITUDE"
        const val EXTRA_LONGITUDE = "longitude"
        const val EXTRA_LONGITUDE_ALIAS = "LONGITUDE"
        const val EXTRA_ALTITUDE_M = "altitude_m"
    }
}
