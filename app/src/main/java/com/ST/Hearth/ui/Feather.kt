package com.ST.Hearth.ui

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Shader

/**
 * Fades a bitmap's edges to transparent (in place), so the logo drawn over the blurred backdrop has no visible
 * border and bleeds into it. Done once per decode, so it costs nothing per frame.
 */
object Feather {
    /** Fraction of the width faded on each side, and of the height at the top and bottom. */
    const val SIDE = 0.24f
    const val TOP = 0.10f
    const val BOTTOM = 0.38f

    fun apply(bmp: Bitmap): Bitmap = apply(bmp, SIDE, TOP, SIDE, BOTTOM)

    /** Fades the given fraction of each edge (left, top, right, bottom) to transparent. */
    fun apply(bmp: Bitmap, left: Float, top: Float, right: Float, bottom: Float): Bitmap {
        val w = bmp.width.toFloat()
        val h = bmp.height.toFloat()
        val canvas = Canvas(bmp)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { xfermode = PorterDuffXfermode(PorterDuff.Mode.DST_IN) }
        // Two passes multiply: horizontal edges, then top/bottom.
        paint.shader = LinearGradient(0f, 0f, w, 0f, stops(), positions(left, right), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        paint.shader = LinearGradient(0f, 0f, 0f, h, stops(), positions(top, bottom), Shader.TileMode.CLAMP)
        canvas.drawRect(0f, 0f, w, h, paint)
        return bmp
    }

    /** Transparent, eased up to opaque, opaque, eased back down to transparent. */
    private fun stops() = intArrayOf(0x00000000, 0x8C000000.toInt(), 0xFF000000.toInt(), 0xFF000000.toInt(), 0x8C000000.toInt(), 0x00000000)

    fun positions(start: Float, end: Float) = floatArrayOf(0f, start * 0.45f, start, 1f - end, 1f - end * 0.45f, 1f)
}
