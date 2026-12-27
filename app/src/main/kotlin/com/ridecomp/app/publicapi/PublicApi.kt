package com.ridecomp.app.publicapi

import android.content.Intent

/**
 * OpenTracks-compatible Public/Dashboard API (original implementation, no OpenTracks code copied;
 * see NOTICE). Another app drives recording with an explicit intent to one of
 * [StartRecording], [StopRecording] or [CreateMarker] in this package, e.g. component
 * `com.mora.ridecomp/com.ridecomp.app.publicapi.StartRecording`.
 *
 * Everything is a no-op while the rider has not enabled the API in
 * Settings → Ride (`RideSettings.isPublicApiEnabled`, off by default), mirroring OpenTracks.
 *
 * [StartRecording] extras (all optional, strings; the short aliases are accepted too):
 * - [EXTRA_TRACK_NAME] (`TRACK_NAME`): applied as the ride name.
 * - [EXTRA_TRACK_DESCRIPTION] (`TRACK_DESCRIPTION` / `DESCRIPTION`), [EXTRA_TRACK_CATEGORY]
 *   (`TRACK_CATEGORY` / `CATEGORY`), [EXTRA_TRACK_ICON] (`TRACK_ICON` / `ICON`): accepted and
 *   echoed back in every dashboard stats intent; RideComp has no description/category/icon
 *   column, so they are not persisted with the ride.
 * - [EXTRA_STATS_TARGET_PACKAGE] + [EXTRA_STATS_TARGET_CLASS]: dashboard receiver that gets the
 *   live stats, see [DashboardStatsBroadcaster]. The class may be fully qualified or relative
 *   (`.StatsReceiver`, expanded with the package).
 */
object PublicApi {
    const val EXTRA_TRACK_NAME = "TRACK_NAME"
    const val EXTRA_TRACK_DESCRIPTION = "TRACK_DESCRIPTION"
    const val EXTRA_TRACK_CATEGORY = "TRACK_CATEGORY"
    const val EXTRA_TRACK_ICON = "TRACK_ICON"
    const val EXTRA_STATS_TARGET_PACKAGE = "STATS_TARGET_PACKAGE"
    const val EXTRA_STATS_TARGET_CLASS = "STATS_TARGET_CLASS"

    /** Action of every dashboard stats broadcast (explicit component, see [DashboardStatsBroadcaster]). */
    const val ACTION_DASHBOARD_STATS = "com.mora.ridecomp.action.DASHBOARD_STATS"

    /** Untrusted extras are trimmed and capped; a ride name never needs more. */
    const val MAX_TEXT_LENGTH = 200
    const val MAX_COMPONENT_LENGTH = 255
}

/** What a [StartRecording] intent asked for; null fields were absent or unusable. */
data class PublicApiStartRequest(
    val trackName: String? = null,
    val trackDescription: String? = null,
    val trackCategory: String? = null,
    val trackIcon: String? = null,
    val statsTargetPackage: String? = null,
    val statsTargetClass: String? = null,
) {
    /** True when a syntactically valid dashboard target was given (checked again before sending). */
    val hasStatsTarget: Boolean get() = statsTargetPackage != null && statsTargetClass != null
}

/** Reads the OpenTracks extras from [intent]; unknown or mistyped extras are ignored, never fatal. */
fun Intent.toPublicApiStartRequest(): PublicApiStartRequest {
    val targetPackage = textExtra(PublicApi.EXTRA_STATS_TARGET_PACKAGE, PublicApi.MAX_COMPONENT_LENGTH)
        ?.takeIf(::isValidPackageName)
    val targetClass = textExtra(PublicApi.EXTRA_STATS_TARGET_CLASS, PublicApi.MAX_COMPONENT_LENGTH)
        ?.let { raw -> if (raw.startsWith(".")) targetPackage?.plus(raw) else raw }
        ?.takeIf(::isValidClassName)
    return PublicApiStartRequest(
        trackName = textExtra(PublicApi.EXTRA_TRACK_NAME, PublicApi.MAX_TEXT_LENGTH),
        trackDescription = textExtra(
            PublicApi.EXTRA_TRACK_DESCRIPTION,
            PublicApi.MAX_TEXT_LENGTH,
            alias = "DESCRIPTION",
        ),
        trackCategory = textExtra(PublicApi.EXTRA_TRACK_CATEGORY, PublicApi.MAX_TEXT_LENGTH, alias = "CATEGORY"),
        trackIcon = textExtra(PublicApi.EXTRA_TRACK_ICON, PublicApi.MAX_TEXT_LENGTH, alias = "ICON"),
        statsTargetPackage = if (targetClass == null) null else targetPackage,
        statsTargetClass = if (targetPackage == null) null else targetClass,
    )
}

private fun Intent.textExtra(key: String, maxLength: Int, alias: String? = null): String? {
    // A caller may send a non-String extra; getStringExtra then returns null (and logs), which is fine.
    val raw = runCatching { getStringExtra(key) }.getOrNull()
        ?: alias?.let { runCatching { getStringExtra(it) }.getOrNull() }
    return raw?.trim()?.take(maxLength)?.takeIf { it.isNotEmpty() }
}

private val PACKAGE_PATTERN = Regex("""[A-Za-z][A-Za-z0-9_]*(\.[A-Za-z][A-Za-z0-9_]*)+""")
private val CLASS_PATTERN = Regex("""[A-Za-z][A-Za-z0-9_$]*(\.[A-Za-z][A-Za-z0-9_$]*)+""")

/** A dotted package name like `org.example.dashboard`; anything else is not a broadcast target. */
fun isValidPackageName(value: String): Boolean = PACKAGE_PATTERN.matches(value)

/** A fully qualified class name like `org.example.dashboard.StatsReceiver` (inner classes keep their `$`). */
fun isValidClassName(value: String): Boolean = CLASS_PATTERN.matches(value)
