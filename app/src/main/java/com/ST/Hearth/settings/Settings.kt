package com.ST.Hearth.settings

import com.ST.Hearth.ui.theme.Accents

enum class MotionLevel { Full, Reduced, Off }

/** Accent value meaning "spectrum drift, following the focused item". */
const val SPECTRUM = -1

data class HearthSettings(
    val motion: MotionLevel = MotionLevel.Full,
    /** [SPECTRUM] or an index into [Accents]. */
    val accent: Int = SPECTRUM,
)

/** A named one-step combination of motion level and ambient mood. */
data class Look(val name: String, val motion: MotionLevel, val accent: Int)

val Looks = listOf(
    Look("Hearth", MotionLevel.Full, SPECTRUM),
    Look("Calm", MotionLevel.Reduced, 0),
    Look("Minimal", MotionLevel.Off, 4),
)

/** The look matching the current settings exactly, or null ("Custom"). */
fun HearthSettings.activeLook(): Look? =
    Looks.firstOrNull { it.motion == motion && it.accent == accent }

fun HearthSettings.withLook(look: Look) = copy(motion = look.motion, accent = look.accent)

fun sanitizeAccent(value: Int): Int = if (value in Accents.indices) value else SPECTRUM
