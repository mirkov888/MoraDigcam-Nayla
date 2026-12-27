package com.ridecomp.feature.settings.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.view.FrameMetrics
import android.view.Window
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import com.ridecomp.feature.settings.R
import com.ridecomp.ui.component.LinkText
import com.ridecomp.ui.component.RideCompCard
import com.ridecomp.ui.component.SectionHeader
import com.ridecomp.ui.theme.RideCompDimens
import com.ridecomp.ui.theme.RideCompTheme
import java.util.Locale
import kotlin.math.ceil

/** Frame-time summary of the samples collected so far; all times are milliseconds of frame work. */
internal data class FrameStats(
    val samples: Int,
    val p50Ms: Double,
    val p95Ms: Double,
    /** Share of frames whose work fit the 120 Hz budget ([FRAME_BUDGET_120_MS]), 0–100. */
    val withinBudgetPercent: Double,
)

/** One 120 Hz frame interval (1000/120), rounded down the way the budget is usually quoted. */
internal const val FRAME_BUDGET_120_MS = 8.3

/** Pure so it can be unit-tested; null when there is nothing to summarise yet. */
internal fun computeFrameStats(samplesMs: List<Double>, budgetMs: Double = FRAME_BUDGET_120_MS): FrameStats? {
    if (samplesMs.isEmpty()) return null
    val sorted = samplesMs.sorted()
    fun percentile(p: Double): Double {
        val rank = ceil(p / 100.0 * sorted.size).toInt().coerceIn(1, sorted.size)
        return sorted[rank - 1]
    }
    return FrameStats(
        samples = sorted.size,
        p50Ms = percentile(50.0),
        p95Ms = percentile(95.0),
        withinBudgetPercent = sorted.count { it <= budgetMs } * 100.0 / sorted.size,
    )
}

/**
 * Settings → Display frame meter: while this card is on screen it collects [FrameMetrics] total durations
 * and shows p50/p95 plus the share of frames inside the 120 Hz work budget, next to the display's current
 * refresh rate. It measures frame work on this screen only — scroll or switch tabs and come back to see
 * those frames; it does not by itself prove the whole app runs at 120 fps.
 *
 * Samples land in a plain buffer on the main thread and Compose state is refreshed only every
 * [REFRESH_EVERY_FRAMES] frames, so the meter does not recompose (and thereby disturb) every frame.
 */
@Composable
internal fun FrameMeterCard(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val window = remember(context) { context.findActivity()?.window }
    val refreshRateHz = remember(context) { context.currentRefreshRateHz() }
    val samples = remember { ArrayDeque<Double>() }
    var stats by remember { mutableStateOf<FrameStats?>(null) }

    DisposableEffect(window) {
        if (window == null || Build.VERSION.SDK_INT < Build.VERSION_CODES.N) {
            onDispose { }
        } else {
            var sinceRefresh = 0
            val listener = Window.OnFrameMetricsAvailableListener { _, metrics, _ ->
                val totalNs = metrics.getMetric(FrameMetrics.TOTAL_DURATION)
                if (totalNs > 0) {
                    if (samples.size >= MAX_SAMPLES) samples.removeFirst()
                    samples.addLast(totalNs / NANOS_PER_MS)
                    if (++sinceRefresh >= REFRESH_EVERY_FRAMES) {
                        sinceRefresh = 0
                        stats = computeFrameStats(samples.toList())
                    }
                }
            }
            window.addOnFrameMetricsAvailableListener(listener, Handler(Looper.getMainLooper()))
            onDispose { window.removeOnFrameMetricsAvailableListener(listener) }
        }
    }

    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(RideCompDimens.cardGap)) {
        SectionHeader(text = stringResource(R.string.display_frame_meter))
        RideCompCard {
            val current = stats
            Text(
                text = stringResource(
                    R.string.display_frame_refresh,
                    refreshRateHz?.let { formatOneDecimal(it.toDouble()) } ?: "—",
                ),
                style = RideCompTheme.typography.bodyStrong,
                color = RideCompTheme.colors.textPrimary,
            )
            if (current == null) {
                Text(
                    text = stringResource(R.string.display_frame_collecting),
                    style = RideCompTheme.typography.caption,
                    color = RideCompTheme.colors.textSecondary,
                )
            } else {
                Text(
                    text = stringResource(
                        R.string.display_frame_stats,
                        formatOneDecimal(current.p50Ms),
                        formatOneDecimal(current.p95Ms),
                        formatOneDecimal(current.withinBudgetPercent),
                        current.samples,
                    ),
                    style = RideCompTheme.typography.body,
                    color = RideCompTheme.colors.textPrimary,
                )
            }
            Text(
                text = stringResource(R.string.display_frame_hint),
                style = RideCompTheme.typography.caption,
                color = RideCompTheme.colors.textSecondary,
            )
            LinkText(
                text = stringResource(R.string.display_frame_reset),
                onClick = {
                    samples.clear()
                    stats = null
                },
            )
        }
    }
}

private fun formatOneDecimal(value: Double): String = String.format(Locale.US, "%.1f", value)

private fun Context.findActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return current as? Activity
}

private fun Context.currentRefreshRateHz(): Float? {
    val display = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
        display
    } else {
        findActivity()?.windowManager?.let {
            @Suppress("DEPRECATION")
            it.defaultDisplay
        }
    }
    return display?.refreshRate?.takeIf { it > 0f }
}

/** About five seconds at 120 Hz; older samples drop out so the numbers follow what the user just did. */
private const val MAX_SAMPLES = 600

/** State refresh cadence: twice a second at 120 Hz, four times slower than the frames being measured. */
private const val REFRESH_EVERY_FRAMES = 60

private const val NANOS_PER_MS = 1_000_000.0
