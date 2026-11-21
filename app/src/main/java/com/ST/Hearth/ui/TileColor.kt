package com.ST.Hearth.ui

/** Picks a tile background from an icon's pixels: the average of the opaque pixels, darkened so white text reads. */
object TileColor {
    private const val FALLBACK = 0xFF2A2D35.toInt()

    fun from(argb: IntArray): Int {
        var r = 0L
        var g = 0L
        var b = 0L
        var n = 0L
        for (p in argb) {
            if ((p ushr 24) < 128) continue
            r += (p shr 16) and 0xFF
            g += (p shr 8) and 0xFF
            b += p and 0xFF
            n++
        }
        if (n == 0L) return FALLBACK
        return darken((r / n).toInt(), (g / n).toInt(), (b / n).toInt())
    }

    /** Scales the colour so its brightest channel is at most 150 of 255 (white text stays readable). */
    private fun darken(r: Int, g: Int, b: Int): Int {
        val max = maxOf(r, g, b)
        val f = if (max > 150) 150.0 / max else 1.0
        return (0xFF shl 24) or ((r * f).toInt() shl 16) or ((g * f).toInt() shl 8) or (b * f).toInt()
    }
}
