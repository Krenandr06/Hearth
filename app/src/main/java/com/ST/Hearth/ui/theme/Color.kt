package com.ST.Hearth.ui.theme

import androidx.compose.ui.graphics.Color

// Cool, dark surfaces ...
val Base = Color(0xFF0A0D14)
val Surface = Color(0xFF161D2C)
val SurfaceFocused = Color(0xFF263148)

// ... with an inner warmth that radiates outward.
val Warmth = Color(0xFFFF9A5C)

val TextPrimary = Color(0xFFEFF3FB)
val TextSecondary = Color(0xFFDDE4F0)

/** Brightest background the ambient shader may produce; text must stay legible on it. */
val BackgroundCeiling = Color(0xFF616161)

class Accent(val name: String, val color: Color)

val Accents = listOf(
    Accent("Ember", Color(0xFFFF8A4C)),
    Accent("Aurora", Color(0xFF5CE0B8)),
    Accent("Tide", Color(0xFF5CA8FF)),
    Accent("Orchid", Color(0xFFC77DFF)),
    Accent("Slate", Color(0xFF8FA3BF)),
)

/** WCAG contrast ratio between two opaque colors. */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    return (maxOf(la, lb) + 0.05f) / (minOf(la, lb) + 0.05f)
}

private fun Color.luminance(): Float {
    fun lin(c: Float) = if (c <= 0.03928f) c / 12.92f else Math.pow(((c + 0.055f) / 1.055f).toDouble(), 2.4).toFloat()
    return 0.2126f * lin(red) + 0.7152f * lin(green) + 0.0722f * lin(blue)
}
