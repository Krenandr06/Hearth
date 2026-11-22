package com.ST.Hearth.ui

/**
 * Where to draw an app's banner so it fills the screen edge to edge with its logo centred in the band above the
 * favourites row (Apple TV style). Pure maths, so it's unit-tested.
 *
 * Starts at full-bleed width, then: shrinks (down to 40%) if the logo would be taller than the band; if it would run
 * under [avoid] (clock and gear) it is first lowered toward the favourites row, and only then shrunk; grows a little (up to 110%; more would look soft) if the logo is small, so it reads prominently. Edges the banner no
 * longer covers are filled by repeating its own edge pixels (shader clamp), so nothing shows a seam.
 *
 * @param logo the logo's box inside the banner as fractions [l, t, r, b]; null means "assume it's centred".
 * @return [scale, dx, dy]: screen = banner * scale + (dx, dy).
 */
object SceneFit {
    private val CENTRED = floatArrayOf(0.2f, 0.25f, 0.8f, 0.75f)

    fun place(
        screenW: Float, imgW: Float, imgH: Float,
        logo: FloatArray?,
        contentL: Float, contentR: Float,
        bandTop: Float, bandBottom: Float,
        avoid: FloatArray? = null,
    ): FloatArray {
        val box = logo ?: CENTRED
        val bleed = screenW / imgW
        val bandH = bandBottom - bandTop
        val logoH = (box[3] - box[1]) * imgH
        val logoW = (box[2] - box[0]) * imgW
        var s = bleed
        // Fit the band (with breathing room) and the content width.
        s = minOf(s * MAX_GROW, bandH * 0.86f / logoH, (contentR - contentL) * 0.9f / logoW)
        s = s.coerceIn(bleed * MIN_SHRINK, bleed * MAX_GROW)
        val cx = (contentL + contentR) / 2f
        val cy = (bandTop + bandBottom) / 2f
        while (true) {
            val dx = cx - (box[0] + box[2]) / 2f * imgW * s
            val centredDy = cy - (box[1] + box[3]) / 2f * imgH * s
            // Prefer lowering the logo toward the favourites row (as far as sitting on it) over shrinking it.
            val loweredDy = bandBottom - box[3] * imgH * s
            for (dy in floatArrayOf(centredDy, maxOf(centredDy, loweredDy))) {
                if (avoid == null || !hits(box, imgW, imgH, s, dx, dy, avoid)) return floatArrayOf(s, dx, dy)
            }
            if (s <= bleed * MIN_SHRINK) return floatArrayOf(s, dx, maxOf(centredDy, loweredDy))
            s -= bleed * 0.02f
        }
    }

    private fun hits(box: FloatArray, imgW: Float, imgH: Float, s: Float, dx: Float, dy: Float, a: FloatArray): Boolean {
        val l = dx + box[0] * imgW * s
        val t = dy + box[1] * imgH * s
        val r = dx + box[2] * imgW * s
        val b = dy + box[3] * imgH * s
        return r > a[0] && l < a[2] && t < a[3] && b > a[1]
    }

    const val MAX_GROW = 1.1f
    const val MIN_SHRINK = 0.4f
}
