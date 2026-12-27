package com.ridecomp.app

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.Display
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ridecomp.app.map.toSources
import com.ridecomp.app.navigation.IncomingDebugScreen
import com.ridecomp.app.navigation.IncomingGpx
import com.ridecomp.app.navigation.IncomingStravaAuth
import com.ridecomp.app.navigation.IncomingWidget
import com.ridecomp.app.widget.RideCompWidget
import com.ridecomp.core.source.DispatcherProvider
import com.ridecomp.core.source.Logger
import com.ridecomp.core.usecase.GetMapLabelsUseCase
import com.ridecomp.core.usecase.MapPackDownloads
import com.ridecomp.core.usecase.ObserveAppThemeUseCase
import com.ridecomp.core.usecase.ObserveRideSettingsUseCase
import com.ridecomp.feature.settings.ui.LocalMapPreviewError
import com.ridecomp.platform.locale.AppLocale
import com.ridecomp.platform.theme.ThemeCache
import com.ridecomp.ui.map.LocalMapCacheLimitBytes
import com.ridecomp.ui.map.LocalMapIoContext
import com.ridecomp.ui.map.LocalMapLabels
import com.ridecomp.ui.map.MapLabelSources
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import org.koin.android.ext.android.inject

/** Single activity hosting the Compose UI. */
class MainActivity : ComponentActivity() {
    private val dispatchers: DispatcherProvider by inject()
    private val observeTheme: ObserveAppThemeUseCase by inject()
    private val observeSettings: ObserveRideSettingsUseCase by inject()
    private val mapPacks: MapPackDownloads by inject()
    private val getMapLabels: GetMapLabelsUseCase by inject()
    private val logger: Logger by inject()
    private val logPreviewError: (Throwable) -> Unit = { logger.warn(TAG, it) { "Example map not read" } }

    /** The chosen app language on Android 8–12 (D-88). */
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(AppLocale.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // The cached theme colors the window and bars before the first frame (T11.9, D-126).
        val theme = ThemeCache.read(this)
        applyWindowTheme(isDark(theme))
        requestRefreshRate(longRide = false)
        if (savedInstanceState == null) {
            IncomingGpx.offer(intent)
            IncomingStravaAuth.offer(intent)
            IncomingWidget.offer(intent)
            IncomingDebugScreen.offer(DevTools.screenRoute(intent))
        }
        setContent {
            // Maps load their native library on the IO dispatcher, not the main thread (T11.2a).
            // The tile cache limit from Settings, given to MapLibre when a map is prepared (T11.11).
            val longRide = remember { observeSettings().map { it.isLongRideEnabled }.distinctUntilChanged() }
            val isLongRide by longRide.collectAsStateWithLifecycle(initialValue = false)
            LaunchedEffect(isLongRide) {
                isLongRideEnabled = isLongRide
                requestRefreshRate(longRide = isLongRide)
            }
            val cacheLimit = remember { observeSettings().map { it.mapCacheLimit.bytes }.distinctUntilChanged() }
            val cacheLimitBytes by cacheLimit.collectAsStateWithLifecycle(initialValue = null)
            // Read by each map as it opens. Another choice gives another reader, so an open map follows it (T27.7).
            // Until the choice is known a map waits, else the first one would read its names twice.
            val details = remember { observeSettings().map { it.mapDetail }.distinctUntilChanged() }
            val mapDetail by details.collectAsStateWithLifecycle(initialValue = null)
            val readMapLabels = remember<suspend () -> MapLabelSources>(mapDetail) {
                { if (mapDetail == null) awaitCancellation() else getMapLabels().toSources() }
            }
            CompositionLocalProvider(
                LocalMapIoContext provides dispatchers.io,
                LocalMapCacheLimitBytes provides cacheLimitBytes,
                LocalMapLabels provides readMapLabels,
                LocalMapPreviewError provides logPreviewError,
            ) {
                AppThemeRoot(initial = theme, observeTheme = observeTheme) {
                    RideCompApp()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        // The display can change while paused (foldable, external screen); re-ask, it is a no-op if already set.
        requestRefreshRate(longRide = isLongRideEnabled)
    }

    /**
     * Ask for the fastest refresh rate this display offers at its current resolution. Without this, many
     * phones keep an app at 60 Hz even on a 120 Hz panel. Same physical size only, so no resolution switch
     * (which would resize the window and reload maps). The system may still cap the rate (battery saver,
     * thermal, per-app setting); this is a request, not a guarantee of 120 fps.
     */
    /** LongRide mode caps the display at 60 Hz; otherwise ask for the fastest mode (stage 4). */
    @Volatile
    private var isLongRideEnabled: Boolean = false

    private fun requestRefreshRate(longRide: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        val screen: Display? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            display
        } else {
            @Suppress("DEPRECATION")
            windowManager.defaultDisplay
        }
        val current = screen?.mode ?: return
        val sameSize = screen.supportedModes
            .filter { it.physicalWidth == current.physicalWidth && it.physicalHeight == current.physicalHeight }
        val best = if (longRide) {
            sameSize.filter { it.refreshRate <= LONG_RIDE_MAX_HZ + REFRESH_EPSILON_HZ }
                .maxByOrNull { it.refreshRate } ?: sameSize.minByOrNull { it.refreshRate }
        } else {
            sameSize.maxByOrNull { it.refreshRate }
        } ?: return
        val attrs = window.attributes
        if (attrs.preferredDisplayModeId == best.modeId) return
        if (best.modeId == current.modeId && attrs.preferredDisplayModeId == 0) return
        attrs.preferredDisplayModeId = best.modeId
        window.attributes = attrs
        logger.info(TAG) {
            "Display mode ${current.refreshRate} Hz -> ${best.refreshRate} Hz " +
                "at ${best.physicalWidth}x${best.physicalHeight}"
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        IncomingGpx.offer(intent)
        IncomingStravaAuth.offer(intent)
        IncomingWidget.offer(intent)
        IncomingDebugScreen.offer(DevTools.screenRoute(intent))
    }

    /**
     * Leaving the app: the widget shows the latest plan, ride and week (T9.2); a map pack download pauses
     * (only while the app is open, BAT-05, T11.12) and resumes from its partial file when started again.
     */
    override fun onStop() {
        super.onStop()
        RideCompWidget.refresh(this)
        if (!isChangingConfigurations) mapPacks.pause()
    }

    private companion object {
        const val TAG = "MainActivity"

        /** Ignore float noise between modes that are really the same rate. */
        const val REFRESH_EPSILON_HZ = 0.5f
        const val LONG_RIDE_MAX_HZ = 60f
    }
}
