package com.ridecomp.core.usecase

import com.ridecomp.core.config.DriveConfig
import com.ridecomp.core.model.DriveBackupInfo
import com.ridecomp.core.model.DriveBackupState
import com.ridecomp.core.model.DriveError
import com.ridecomp.core.model.DriveStamps
import com.ridecomp.core.repository.ActivityRepository
import com.ridecomp.core.source.Clock
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.DriveAuthorizer
import com.ridecomp.core.source.DriveBackupStore
import com.ridecomp.core.source.NetworkStatusSource
import com.ridecomp.core.source.RideController
import com.ridecomp.core.util.runCatchingCancellable
import kotlinx.coroutines.channels.BufferOverflow
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.merge
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

public enum class DriveTrigger {
    /** A ride was saved or the app was opened. */
    AUTOMATIC,

    /** "Back up now". */
    MANUAL,

    /** "Back up now" after the rider agreed to use mobile data this once. */
    MANUAL_MOBILE_DATA,
}

public enum class DriveSkip {
    NOT_CONNECTED,
    NO_PASSWORD,
    AUTOMATIC_OFF,
    RIDE,
    NO_RIDES,
    NO_CHANGE,
    NO_NETWORK,
    WAITING_WIFI,

    /** The last automatic try failed a moment ago and nothing changed: the next one waits. */
    JUST_FAILED,

    /** Disconnected or another password while the run was busy. */
    ACCOUNT_CHANGED,
}

public sealed interface DriveRunResult {
    public data class Done(val info: DriveBackupInfo) : DriveRunResult

    public data class Skipped(val reason: DriveSkip) : DriveRunResult

    public data class Failed(val error: DriveError) : DriveRunResult
}

/** One finished run; [number] tells two runs with the same result apart. */
public data class DriveRun(val number: Int, val trigger: DriveTrigger, val result: DriveRunResult)

/** Asks the app for a backup: it runs there, so leaving the screen does not stop it. Single instance. */
public class DriveBackupRequests {
    private val requests =
        MutableSharedFlow<DriveTrigger>(
            extraBufferCapacity = WAITING_REQUESTS,
            onBufferOverflow = BufferOverflow.DROP_OLDEST,
        )

    public val flow: Flow<DriveTrigger> = requests.asSharedFlow()

    public fun request(trigger: DriveTrigger) {
        requests.tryEmit(trigger)
    }

    private companion object {
        /** Room for more than one: opening the app must not push out a press on the button. */
        const val WAITING_REQUESTS = 8
    }
}

/** What the backup screen shows. */
public data class DriveBackupStatus(
    val state: DriveBackupState,
    val rideCount: Int = 0,
    val isRunning: Boolean = false,
    val lastRun: DriveRun? = null,
    /** Time for the one question "do you still know your password?". */
    val isPasswordDue: Boolean = false,
) {
    /** Rides that exist only on this phone. */
    val unsafeRides: Int
        get() {
            val more = maxOf(0, rideCount - (state.last?.rideCount ?: 0))
            // As many deleted as added, or one edited: at least one is not on Drive as it is here.
            return if (more == 0 && rideCount > 0 && state.unsafeSinceMs != null) 1 else more
        }

    val isSafe: Boolean get() = state.last != null && state.unsafeSinceMs == null && unsafeRides == 0
}

public class ObserveDriveBackupUseCase(
    private val store: DriveBackupStore,
    private val authorizer: DriveAuthorizer,
    private val activities: ActivityRepository,
    private val run: RunDriveBackupUseCase,
    private val clock: Clock,
) {
    public operator fun invoke(): Flow<DriveBackupStatus> = combine(
        store.observe(),
        activities.observeFinishedCount(),
        run.isRunning,
        run.lastRun,
    ) { state, count, isRunning, last ->
        DriveBackupStatus(state, count, isRunning, last, DriveReminders.isPasswordDue(state, clock.nowMs()))
    }

    /** False on phones without Google Play services. */
    public suspend fun isAvailable(): Boolean = authorizer.isAvailable()
}

internal object DriveReminders {
    fun isOverdue(state: DriveBackupState, nowMs: Long): Boolean =
        isPast(state.unsafeSinceMs, DriveConfig.OVERDUE_DAYS, nowMs)

    fun isPasswordDue(state: DriveBackupState, nowMs: Long): Boolean = state.isReady &&
        !state.isPasswordChecked &&
        isPast(state.passwordSetAtMs, DriveConfig.PASSWORD_CHECK_DAYS, nowMs)

    private fun isPast(sinceMs: Long?, days: Long, nowMs: Long): Boolean =
        sinceMs != null && nowMs - sinceMs >= days * BackupReminderConfig.MS_PER_DAY
}

/** What may hold back or stop a backup, grouped to keep the constructor short (KT-05). */
public class DriveConditions(private val network: NetworkStatusSource, private val controller: RideController) {
    internal val isRiding: Boolean get() = controller.liveRide.value.isRideInProgress()

    internal suspend fun networkObstacle(isMobileAllowed: Boolean): DriveSkip? {
        val status = network.observe().first()
        return when {
            !status.isConnected -> DriveSkip.NO_NETWORK
            !status.isUnmetered && !isMobileAllowed -> DriveSkip.WAITING_WIFI
            else -> null
        }
    }

    /** Emits when a running upload has to give way. A lost connection does not: that upload is resumed. */
    internal fun stops(isMobileAllowed: Boolean): Flow<DriveSkip> = merge(
        controller.liveRide.filter { it.isRideInProgress() }.map { DriveSkip.RIDE },
        network.observe().filter { it.isConnected && !it.isUnmetered && !isMobileAllowed }
            .map { DriveSkip.WAITING_WIFI },
    )
}

/**
 * One Drive backup, if one is needed (Phase 30, DESIGN "Kapan backup berjalan"). Single instance: a second
 * request waits for the first and then finds nothing new. Nothing old is deleted before the new file is known
 * to be whole, and a ride that starts stops the upload.
 */
public class RunDriveBackupUseCase(
    private val store: DriveBackupStore,
    private val uploader: DriveUploader,
    private val activities: ActivityRepository,
    private val conditions: DriveConditions,
    private val clock: Clock,
    private val dispatchers: DispatcherProvider,
) {
    private val mutex = Mutex()
    private val running = MutableStateFlow(false)
    private val latest = MutableStateFlow<DriveRun?>(null)
    private var lastLookAtMs: Long? = null
    private var failedAt: Pair<String, Long>? = null

    public val isRunning: StateFlow<Boolean> = running.asStateFlow()

    /** Null until something ran since the app started. */
    public val lastRun: StateFlow<DriveRun?> = latest.asStateFlow()

    public suspend operator fun invoke(trigger: DriveTrigger): DriveRunResult = mutex.withLock {
        withContext(dispatchers.io) {
            runCatchingCancellable { runOnce(trigger) }.getOrElse { uploader.crashed(it) }
        }.also { result ->
            latest.update { DriveRun((it?.number ?: 0) + 1, trigger, result) }
        }
    }

    private suspend fun runOnce(trigger: DriveTrigger): DriveRunResult {
        val state = store.get()
        val reason = when {
            !state.isConnected -> DriveSkip.NOT_CONNECTED
            conditions.isRiding -> DriveSkip.RIDE
            // An empty phone never pushes good backups out.
            activities.observeFinishedCount().first() == 0 -> DriveSkip.NO_RIDES
            else -> null
        }
        return if (reason == null) runIfChanged(state, trigger) else DriveRunResult.Skipped(reason)
    }

    private suspend fun runIfChanged(state: DriveBackupState, trigger: DriveTrigger): DriveRunResult {
        val rides = uploader.stamp(StampScope.RIDES)
        val isMobileAllowed = state.usesMobileData || trigger == DriveTrigger.MANUAL_MOBILE_DATA
        val isSame = isOnDrive(state, rides, trigger, isMobileAllowed)
        store.save(state) {
            if (isSame) {
                it.copy(problem = null, unsafeSinceMs = null)
            } else {
                it.copy(unsafeSinceMs = it.unsafeSinceMs ?: clock.nowMs())
            }
        }
        val reason = if (isSame) DriveSkip.NO_CHANGE else obstacle(state, rides, trigger, isMobileAllowed)
        if (reason != null) return DriveRunResult.Skipped(reason)
        val stamps = DriveStamps(rides, uploader.stamp(StampScope.ALL))
        return uploadUnlessStopped(state, stamps, isMobileAllowed).also { result ->
            failedAt = if (result is DriveRunResult.Failed) rides to clock.nowMs() else null
        }
    }

    private suspend fun obstacle(
        state: DriveBackupState,
        rides: String,
        trigger: DriveTrigger,
        isMobileAllowed: Boolean,
    ): DriveSkip? = when {
        !state.isReady -> DriveSkip.NO_PASSWORD
        trigger != DriveTrigger.AUTOMATIC -> conditions.networkObstacle(isMobileAllowed)
        !state.isAutomatic -> DriveSkip.AUTOMATIC_OFF
        hasJustFailed(state, rides) -> DriveSkip.JUST_FAILED
        else -> conditions.networkObstacle(isMobileAllowed)
    }

    /** Connecting again or a new password clears the problem, and with it this wait. */
    private fun hasJustFailed(state: DriveBackupState, rides: String): Boolean {
        val (failedRides, atMs) = failedAt ?: return false
        return state.problem != null &&
            failedRides == rides &&
            clock.nowMs() - atMs in 0 until DriveConfig.RETRY_AFTER_MS
    }

    /** True when Drive has this phone's rides, for the button also everything else, and the file is still there. */
    @Suppress("ReturnCount") // Changed, no look needed, still there, or gone.
    private suspend fun isOnDrive(
        state: DriveBackupState,
        rides: String,
        trigger: DriveTrigger,
        isMobileAllowed: Boolean,
    ): Boolean {
        val isAutomatic = trigger == DriveTrigger.AUTOMATIC
        val isSame = state.stamps?.rides == rides &&
            (isAutomatic || state.stamps.all == uploader.stamp(StampScope.ALL))
        if (!isSame) return false
        val isLookDue = lastLookAtMs?.let { clock.nowMs() - it !in 0 until DriveConfig.LOOK_EVERY_MS } ?: true
        val canLook = conditions.networkObstacle(isMobileAllowed) == null
        if ((isAutomatic && !isLookDue) || !canLook) return true
        lastLookAtMs = clock.nowMs()
        if (!uploader.isGoneFromDrive(state.lastFileId)) return true
        // Forgotten at once: if this run is stopped, the next one still knows.
        store.save(state) { it.copy(last = null, lastFileId = null, stamps = null) }
        return false
    }

    /** The upload, given up as soon as a ride starts or only mobile data is left. */
    private suspend fun uploadUnlessStopped(
        state: DriveBackupState,
        stamps: DriveStamps,
        isMobileAllowed: Boolean,
    ): DriveRunResult {
        running.value = true
        try {
            return merge<DriveRunResult>(
                flow { emit(uploader.upload(state, stamps)) },
                conditions.stops(isMobileAllowed).map { DriveRunResult.Skipped(it) },
                store.observe().filter { it.account != state.account || it.key != state.key }
                    .map { DriveRunResult.Skipped(DriveSkip.ACCOUNT_CHANGED) },
            ).first()
        } finally {
            running.value = false
        }
    }
}
