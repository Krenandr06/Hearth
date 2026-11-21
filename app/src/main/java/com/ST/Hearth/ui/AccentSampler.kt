package com.ST.Hearth.ui

import android.graphics.Bitmap
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import kotlin.math.max
import kotlin.math.min

/**
 * Picks a lively accent from ARGB pixels: colors are weighted by saturation and opacity,
 * then pushed into a range that looks good on Hearth's dark background.
 */
fun dominantAccent(argb: IntArray, fallback: Color = Color(0xFF8FA3BF)): Color {
    var r = 0.0
    var g = 0.0
    var b = 0.0
    var total = 0.0
    for (p in argb) {
        val a = (p ushr 24) / 255.0
        val pr = ((p shr 16) and 0xFF) / 255.0
        val pg = ((p shr 8) and 0xFF) / 255.0
        val pb = (p and 0xFF) / 255.0
        val mx = max(pr, max(pg, pb))
        val mn = min(pr, min(pg, pb))
        val sat = if (mx == 0.0) 0.0 else (mx - mn) / mx
        val w = a * (0.05 + sat * sat) * (0.3 + mx)
        r += pr * w; g += pg * w; b += pb * w; total += w
    }
    if (total <= 0.0) return fallback
    var cr = r / total
    var cg = g / total
    var cb = b / total
    // Normalize brightness so dark logos still produce a visible accent.
    val peak = max(cr, max(cg, cb))
    if (peak < 0.01) return fallback
    val scale = 0.85 / peak
    cr = min(1.0, cr * scale); cg = min(1.0, cg * scale); cb = min(1.0, cb * scale)
    return Color(cr.toFloat(), cg.toFloat(), cb.toFloat())
}

fun dominantAccent(bitmap: Bitmap): Color {
    val small = Bitmap.createScaledBitmap(bitmap, 8, 8, true)
    val pixels = IntArray(64)
    small.getPixels(pixels, 0, 8, 0, 0, 8, 8)
    if (small !== bitmap) small.recycle()
    return dominantAccent(pixels)
}

@Suppress("unused")
private fun Color.argb() = toArgb()
