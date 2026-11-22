package com.ST.Hearth.ui

import kotlin.math.abs

/**
 * Finds the logo inside a TV banner by trimming its plain background. A pixel counts as background when it
 * matches the banner's edge in its own row or column (left/right/top/bottom edge pixel), which also handles
 * vertical and horizontal gradient backgrounds. Returns [left, top, right, bottom) or null to keep the whole
 * banner (nothing found, or the "logo" is practically the whole image, e.g. a photo).
 */
object LogoTrim {
    const val THRESHOLD = 60

    fun bounds(px: IntArray, w: Int, h: Int, threshold: Int = THRESHOLD): IntArray? {
        require(px.size == w * h && w >= 3 && h >= 3)
        val rowCount = IntArray(h)
        val colCount = IntArray(w)
        for (y in 0 until h) {
            val left = px[y * w]
            val right = px[y * w + w - 1]
            for (x in 0 until w) {
                val p = px[y * w + x]
                if (isBackground(p, left, threshold) || isBackground(p, right, threshold) ||
                    isBackground(p, px[x], threshold) || isBackground(p, px[(h - 1) * w + x], threshold)
                ) continue
                rowCount[y]++
                colCount[x]++
            }
        }
        val t = rowCount.indexOfFirst { it >= 2 }
        if (t < 0) return null
        val b = rowCount.indexOfLast { it >= 2 } + 1
        val l = colCount.indexOfFirst { it >= 2 }
        val r = colCount.indexOfLast { it >= 2 } + 1
        val area = (r - l).toLong() * (b - t)
        if (area >= w.toLong() * h * 92 / 100) return null
        return intArrayOf(l, t, r, b)
    }

    private fun isBackground(p: Int, ref: Int, threshold: Int): Boolean {
        val pa = p ushr 24
        val ra = ref ushr 24
        if (pa < 128 || ra < 128) return (pa < 128) == (ra < 128) || pa < 128
        val d = abs(((p shr 16) and 0xFF) - ((ref shr 16) and 0xFF)) +
            abs(((p shr 8) and 0xFF) - ((ref shr 8) and 0xFF)) +
            abs((p and 0xFF) - (ref and 0xFF))
        return d <= threshold
    }
}
