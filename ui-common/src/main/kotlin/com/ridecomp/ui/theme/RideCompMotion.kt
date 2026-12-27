package com.ridecomp.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.TweenSpec
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween

/**
 * Durations of the few animations off the ride screen. The phone's "remove animations" setting makes them instant.
 *
 * Frame pacing: durations are whole frame counts at both 120 Hz (8.33 ms/frame) and 60 Hz, so an animation
 * lands on vsync boundaries instead of ending mid-frame on a high-refresh display — [FAST_MS] is 18 frames at
 * 120 Hz (9 at 60 Hz), [FADE_MS] is 30 frames at 120 Hz (15 at 60 Hz). Prefer [fast]/[fade] (alpha, colour,
 * translation/scale through a graphics layer) over animating size, width, padding or alignment, which force a
 * layout pass on every frame.
 */
object RideCompMotion {
    /** Small state change: chip, toggle, tab highlight, screen crossfade. */
    const val FAST_MS = 150

    /** One picture, text or colour turning into another. */
    const val FADE_MS = 250

    fun <T> fast(): TweenSpec<T> = tween(FAST_MS)

    fun <T> fade(): TweenSpec<T> = tween(FADE_MS)

    /**
     * For a value that must follow a finger or a toggle without overshoot. A spring is sampled per vsync by
     * Compose, so it already follows the display rate; medium stiffness settles in roughly [FAST_MS] instead
     * of the long tail of the default low-stiffness spring.
     */
    fun <T> snappy(): SpringSpec<T> = spring(Spring.DampingRatioNoBouncy, Spring.StiffnessMedium)
}
