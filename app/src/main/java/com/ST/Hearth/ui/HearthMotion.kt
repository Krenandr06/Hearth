package com.ST.Hearth.ui

import androidx.compose.runtime.staticCompositionLocalOf
import com.ST.Hearth.settings.MotionLevel

/** The lower of the viewer's chosen level and what the system allows. */
fun effectiveMotion(chosen: MotionLevel, systemAnimatorScale: Float): MotionLevel =
    if (systemAnimatorScale <= 0f) MotionLevel.Off else chosen

/** One place to tune how Hearth moves. Every animation takes its duration from here. */
class HearthMotion(val level: MotionLevel) {
    /** Scales a base duration in milliseconds for the current level. */
    fun ms(base: Int): Int = when (level) {
        MotionLevel.Full -> base
        MotionLevel.Reduced -> base / 2
        MotionLevel.Off -> 0
    }

    /** Speed multiplier for the ambient glow drift. */
    val drift: Float
        get() = when (level) {
            MotionLevel.Full -> 1f
            MotionLevel.Reduced -> 0.35f
            MotionLevel.Off -> 0f
        }
}

val LocalMotion = staticCompositionLocalOf { HearthMotion(MotionLevel.Full) }
