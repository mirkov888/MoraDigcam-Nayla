package com.ridecomp.core.model

import com.ridecomp.core.config.AutoPauseConfig
import com.ridecomp.core.config.ProfileDefaults
import com.ridecomp.core.config.ReminderConfig
import com.ridecomp.core.engine.map.MapCacheLimit
import com.ridecomp.core.engine.map.MapDetailChoice
import com.ridecomp.core.engine.map.OfflineMapLimit
import com.ridecomp.core.engine.map.OnlineMapMode
import com.ridecomp.core.engine.voice.VoiceSettings
import java.time.Instant
import java.time.ZoneOffset

public enum class Sex { MALE, FEMALE }

/** App colors (T11.9, D-110): dark, light, or following the phone. Dark by default so nothing changes. */
public enum class AppTheme {
    DARK,
    LIGHT,
    SYSTEM,
    ;

    public companion object {
        public val DEFAULT: AppTheme = DARK
    }
}

/** Riding position → CdA for estimated power (05-DATA-MODEL §3.7). */
public enum class RidingPosition { TOPS, HOODS, DROPS }

/** Surface → rolling resistance for estimated power. */
public enum class Surface { ROAD, GRAVEL }

public enum class UnitSystem { METRIC, IMPERIAL }

/** Screen behaviour during a ride (02-DESIGN §6). */
public enum class ScreenMode { ALWAYS_ON, AUTO_DIM, OFF }

/** Automatic battery modes (12-FEATURE-SPECS §3), ordered from least to most restrictive. */
public enum class BatteryMode { NORMAL, SAVER, CRITICAL, EMERGENCY }

/** Rider profile (05-DATA-MODEL `profile`). */
public data class RiderProfile(
    val weightKg: Double = ProfileDefaults.WEIGHT_KG,
    val bikeWeightKg: Double = ProfileDefaults.BIKE_WEIGHT_KG,
    val wheelCircumferenceMm: Int = ProfileDefaults.WHEEL_CIRCUMFERENCE_MM,
    val hrMaxBpm: Int? = null,
    val hrRestBpm: Int? = null,
    val ftpW: Int? = null,
    val birthYear: Int? = null,
    val sex: Sex? = null,
    val ridingPosition: RidingPosition = RidingPosition.HOODS,
    val surface: Surface = Surface.ROAD,
)

/**
 * Settings that shape a recording. In Phase 2 these move into activity profiles (12-FEATURE-SPECS §4);
 * until then one global set is used.
 */
public data class RideSettings(
    val isAutoPauseEnabled: Boolean = AutoPauseConfig.IS_ENABLED_DEFAULT,
    val autoPauseSpeedMps: Double = AutoPauseConfig.SPEED_THRESHOLD_MPS,
    val autoPauseDelayS: Int = AutoPauseConfig.DELAY_DEFAULT_S,
    val idlePromptMin: Int = AutoPauseConfig.IDLE_PROMPT_DEFAULT_MIN,
    /** Auto lap distance; null = off. */
    val autoLapM: Double? = null,
    /** Drink reminder interval of moving time; null = off, or [drinkIntervalKm] is used instead. */
    val drinkIntervalMin: Int? = ReminderConfig.DRINK_INTERVAL_DEFAULT_MIN,
    /** Drink reminder interval of distance ridden, km; null = unused. Exclusive with [drinkIntervalMin] (T21.1). */
    val drinkIntervalKm: Double? = null,
    /** Eat reminder interval of moving time; null = off, or [eatIntervalKm] is used instead. */
    val eatIntervalMin: Int? = ReminderConfig.EAT_INTERVAL_DEFAULT_MIN,
    /** Eat reminder interval of distance ridden, km; null = unused. Exclusive with [eatIntervalMin] (T21.1). */
    val eatIntervalKm: Double? = null,
    val screenMode: ScreenMode = ScreenMode.AUTO_DIM,
    /** The user may disable the Saver mode only (12-FEATURE-SPECS §3). */
    val isBatterySaverEnabled: Boolean = true,
    /** Volume Up = lap, Volume Down = pause/resume on the ride screen (02-DESIGN §3.4, T2.12). */
    val isVolumeButtonsEnabled: Boolean = false,
    val unitSystem: UnitSystem = UnitSystem.METRIC,
    /** Online map tiles: Wi‑Fi and data, Wi‑Fi only, or never (D-90). */
    val onlineMapMode: OnlineMapMode = OnlineMapMode.ALWAYS,
    /** Space the online map's tile cache may use (T11.11). */
    val mapCacheLimit: MapCacheLimit = MapCacheLimit.DEFAULT,
    /** Space all offline maps together may use (T11.14). */
    val offlineMapLimit: OfflineMapLimit = OfflineMapLimit.DEFAULT,
    /** How much the maps name (T27.7); by default what suits this phone. */
    val mapDetail: MapDetailChoice = MapDetailChoice.DEFAULT,
    /** Spoken distance, laps and reminders (T7.1); off by default. */
    val voice: VoiceSettings = VoiceSettings(),
    /** Alert once per ride near/after sunset (T21.3); off by default. */
    val isLightReminderEnabled: Boolean = false,
    /** Minutes before sunset to warn, when [isLightReminderEnabled] (T21.3). */
    val lightReminderMinutesBefore: Int = ReminderConfig.LIGHT_MINUTES_BEFORE_SUNSET_DEFAULT,
    /** Planned hours of a long ride, for which the GPS may slow down to save battery (T28.0); null = off. */
    val longRideHours: Int? = null,
    /** Forecast before a ride, for which the rounded place is sent to the weather service (T26.1); off by default. */
    val isWeatherEnabled: Boolean = false,
    /** Auto-export GPX+KML+KMZ to Downloads after a ride is saved (stage 2); off by default. */
    val isAutoExportEnabled: Boolean = false,
    /**
     * OpenTracks-compatible Public/Dashboard API: other apps may start/stop a recording, create a
     * marker and receive live stats (incl. position) at a target they name. Off by default; while
     * off every public-API entry point is a no-op.
     */
    val isPublicApiEnabled: Boolean = false,
    /**
     * LongRide mode (stage 4): everything else slows down so the phone lasts — display capped at
     * 60 Hz, battery Saver floor (breadcrumb map, auto-dim), no online tiles — but GPS stays at
     * full 1 Hz accuracy and the planned-hours slow-GPS above is ignored. Off by default.
     */
    val isLongRideEnabled: Boolean = false,
)

/** Age in whole years at [nowMs] (UTC year difference), or null without a birth year. */
public fun RiderProfile.ageYears(nowMs: Long): Int? =
    birthYear?.let { Instant.ofEpochMilli(nowMs).atZone(ZoneOffset.UTC).year - it }
