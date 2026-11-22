package com.ST.Hearth.ui

/**
 * Places the logo in the shelf box (top of the screen down to the top of the favourites row): as large as
 * the box allows at the logo's own aspect ratio, centred horizontally, sitting on the box's bottom edge, and
 * shrunk only as far as needed so it never runs under [avoid] (the clock and gear).
 * Returns [left, top, width, height].
 */
object LogoFit {
    fun place(
        boxL: Float, boxT: Float, boxR: Float, boxB: Float,
        aspect: Float,
        avoid: FloatArray? = null,
        maxHeightFraction: Float = 1f,
    ): FloatArray {
        val boxW = boxR - boxL
        val boxH = boxB - boxT
        val h0 = minOf(boxH * maxHeightFraction, boxW / aspect)
        val cx = (boxL + boxR) / 2f
        var s = 1f
        while (true) {
            val h = h0 * s
            val w = h * aspect
            val left = cx - w / 2f
            val top = boxB - h
            val hits = avoid != null && left + w > avoid[0] && left < avoid[2] && top < avoid[3] && boxB > avoid[1]
            if (!hits || s <= MIN_SCALE) return floatArrayOf(left, top, w, h)
            s -= 0.02f
        }
    }

    private const val MIN_SCALE = 0.4f
}
