package com.ST.Hearth.ui

/** Picks a tile background from an icon's pixels: the average of the opaque pixels, darkened so white text reads. */
object TileColor {
    /** The art's most striking colour; see [palette]. Null when the art has no real colour. */
    fun accent(bitmap: android.graphics.Bitmap): Int? = palette(bitmap)?.first

    /**
     * The art's two strongest colours (primary, and a clearly different second one or null): pixels weighted by how
     * saturated and bright they are, grouped into 12 hue buckets, so white backgrounds and greys don't wash them out
     * and a multicoloured icon doesn't average to mud. Null when the art has no real colour.
     */
    fun palette(bitmap: android.graphics.Bitmap): Pair<Int, Int?>? {
        val small = android.graphics.Bitmap.createScaledBitmap(bitmap, 32, 18, true)
        val px = IntArray(32 * 18)
        small.getPixels(px, 0, 32, 0, 0, 32, 18)
        if (small !== bitmap) small.recycle()
        val hsv = FloatArray(3)
        val weight = DoubleArray(12)
        val sum = Array(12) { DoubleArray(3) }
        for (p in px) {
            if ((p ushr 24) < 128) continue
            android.graphics.Color.colorToHSV(p, hsv)
            if (hsv[1] < 0.25f || hsv[2] < 0.25f) continue
            val w = (hsv[1] * hsv[1] * hsv[2]).toDouble()
            val k = ((hsv[0] / 30f).toInt()).coerceIn(0, 11)
            weight[k] += w
            sum[k][0] += ((p shr 16) and 0xFF) * w
            sum[k][1] += ((p shr 8) and 0xFF) * w
            sum[k][2] += (p and 0xFF) * w
        }
        fun score(k: Int) = weight[k] + 0.5 * (weight[(k + 1) % 12] + weight[(k + 11) % 12])
        fun colour(k: Int): Int {
            val ks = intArrayOf(k, (k + 1) % 12, (k + 11) % 12)
            val total = ks.sumOf { weight[it] }
            return (0xFF shl 24) or
                ((ks.sumOf { sum[it][0] } / total).toInt() shl 16) or
                ((ks.sumOf { sum[it][1] } / total).toInt() shl 8) or
                (ks.sumOf { sum[it][2] } / total).toInt()
        }
        val best = (0 until 12).maxByOrNull { score(it) } ?: return null
        val bucket = intArrayOf(best, (best + 1) % 12, (best + 11) % 12).sumOf { weight[it] }
        if (bucket < 0.6) return null // under ~1% of the pixels carry real colour
        // A second colour: the strongest bucket at least two hue steps away, if it carries a fair share.
        val second = (0 until 12).filter { val d = minOf((it - best + 12) % 12, (best - it + 12) % 12); d >= 2 }
            .maxByOrNull { score(it) }
        val secondColour = second?.takeIf { score(it) >= 0.3 * score(best) && weight[it] > 0.3 }?.let { colour(it) }
        return colour(best) to secondColour
    }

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
