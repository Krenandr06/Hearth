package com.ST.Hearth.ui

/**
 * Separable box blur on ARGB pixels. Used on a 64x36 copy of a banner (about 2k pixels), so it costs
 * well under a millisecond and gives a soft top-shelf backdrop on API 28, where RenderEffect doesn't exist.
 */
object BoxBlur {

    fun blur(src: IntArray, w: Int, h: Int, radius: Int, passes: Int): IntArray {
        require(src.size == w * h)
        var a = src.copyOf()
        var b = IntArray(a.size)
        repeat(passes) {
            pass(a, b, w, h, radius, horizontal = true)
            pass(b, a, w, h, radius, horizontal = false)
        }
        return a
    }

    private fun pass(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int, horizontal: Boolean) {
        val lines = if (horizontal) h else w
        val len = if (horizontal) w else h
        for (line in 0 until lines) {
            for (i in 0 until len) {
                var sa = 0; var sr = 0; var sg = 0; var sb = 0; var n = 0
                for (k in (i - r).coerceAtLeast(0)..(i + r).coerceAtMost(len - 1)) {
                    val p = src[if (horizontal) line * w + k else k * w + line]
                    sa += p ushr 24; sr += (p shr 16) and 0xFF; sg += (p shr 8) and 0xFF; sb += p and 0xFF; n++
                }
                dst[if (horizontal) line * w + i else i * w + line] =
                    ((sa / n) shl 24) or ((sr / n) shl 16) or ((sg / n) shl 8) or (sb / n)
            }
        }
    }
}
