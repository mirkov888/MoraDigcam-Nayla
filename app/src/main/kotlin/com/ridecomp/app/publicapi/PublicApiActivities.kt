package com.ridecomp.app.publicapi

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.lifecycle.lifecycleScope
import com.ridecomp.core.engine.recording.RideAction
import com.ridecomp.core.model.RideStatus
import com.ridecomp.core.repository.SettingsRepository
import com.ridecomp.core.source.Logger
import com.ridecomp.core.source.RideController
import com.ridecomp.core.usecase.AddRideMarkerUseCase
import com.ridecomp.core.util.runCatchingCancellable
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import org.koin.android.ext.android.inject

/**
 * Base of the OpenTracks-compatible Public API activities (see [PublicApi]). Invisible
 * (translucent theme in the manifest, no recents entry): checks the rider's opt-in, does the one
 * thing, finishes. While the API is disabled in Settings every entry point is a no-op, so an
 * exported activity alone never starts recording or leaks stats.
 */
abstract class PublicApiActivity : ComponentActivity() {
    protected val controller: RideController by inject()
    protected val dashboard: DashboardStatsBroadcaster by inject()
    private val settings: SettingsRepository by inject()
    protected val logger: Logger by inject()

    /** Runs [action] only when the rider enabled the Public API; always finishes afterwards. */
    protected fun runIfEnabled(action: suspend () -> Unit) {
        lifecycleScope.launch {
            try {
                val isEnabled = runCatchingCancellable { settings.getRideSettings().isPublicApiEnabled }
                    .onFailure { logger.warn(TAG, it) { "Public API: reading settings failed, ignored" } }
                    .getOrDefault(false)
                if (isEnabled) {
                    runCatchingCancellable { action() }
                        .onFailure { logger.warn(TAG, it) { "Public API: ${javaClass.simpleName} failed" } }
                } else {
                    logger.info(TAG) { "Public API is off in Settings, ${javaClass.simpleName} ignored" }
                }
            } finally {
                finish()
            }
        }
    }

    companion object {
        const val TAG = "PublicApi"
    }
}

/**
 * Starts a recording (OpenTracks `StartRecording`). Uses the rider's selected bike/profile,
 * exactly like pressing start without the pre-ride check; GPS/sensor permissions are whatever
 * the app already holds (nothing is requested here). If a ride is already running it is left
 * untouched — only a dashboard target from this intent is attached to it.
 */
class StartRecording : PublicApiActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val request = intent.toPublicApiStartRequest()
        runIfEnabled {
            val isAlreadyRiding = controller.liveRide.value.status != RideStatus.IDLE
            if (isAlreadyRiding) {
                logger.info(TAG) { "Public API: ride already running, start ignored" }
            } else {
                // Null profile: ResolveRideStartUseCase picks the selected bike's profile.
                controller.start(profileId = null)
            }
            dashboard.onRecordingStarted(request, applyTrackName = !isAlreadyRiding)
        }
    }
}

/**
 * Stops the recording and saves it (OpenTracks `StopRecording`): FINISH, wait until the ride is
 * really finished, then SAVE — the same order as the summary screen, so nothing is discarded.
 * A ride already waiting on the summary screen (FINISHED) is saved as-is. No ride: no-op.
 * Dashboard stats get one final intent and then stop (see [DashboardStatsBroadcaster]).
 */
class StopRecording : PublicApiActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runIfEnabled {
            when (controller.liveRide.value.status) {
                RideStatus.IDLE -> {
                    logger.info(TAG) { "Public API: no ride running, stop ignored" }
                    dashboard.stop()
                }
                RideStatus.FINISHED -> controller.perform(RideAction.SAVE)
                RideStatus.RECORDING, RideStatus.PAUSED, RideStatus.AUTO_PAUSED -> {
                    controller.perform(RideAction.FINISH)
                    val settled = withTimeoutOrNull(FINISH_TIMEOUT_MS) {
                        controller.liveRide.first {
                            it.status == RideStatus.FINISHED || it.status == RideStatus.IDLE
                        }
                    }
                    if (settled == null) {
                        logger.warn(TAG) { "Public API: ride did not finish in time, saving anyway" }
                    }
                    if (controller.liveRide.value.status != RideStatus.IDLE) {
                        controller.perform(RideAction.SAVE)
                    }
                }
            }
        }
    }

    private companion object {
        const val FINISH_TIMEOUT_MS = 10_000L
    }
}

/** Drops a marker on the running ride (OpenTracks `CreateMarker`); no ride: no-op. */
class CreateMarker : PublicApiActivity() {
    private val addMarker: AddRideMarkerUseCase by inject()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        runIfEnabled {
            val marker = addMarker(controller.activeActivityId.value, controller.liveRide.value)
            if (marker == null) logger.info(TAG) { "Public API: no ride running, marker ignored" }
        }
    }
}
