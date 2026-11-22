package com.ST.Hearth.ui

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ComposeShader
import android.graphics.LinearGradient
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.Shader
import android.util.AttributeSet
import android.view.View

/**
 * One app's banner as an Apple TV-style background, edge to edge:
 *  - heavy blur everywhere (the colour field behind the app rows),
 *  - a light blur on top, fading out further down the grid,
 *  - the sharp banner on top of that: fully sharp in the band above the favourites row, dissolving behind it.
 * All three use the same placement (SceneFit), so they line up exactly and there is no seam. Where the banner
 * doesn't reach the screen edge, its own edge pixels are repeated (shader CLAMP).
 * Drawn into a hardware layer: redrawn only when the scene or geometry changes; moving or fading it is cheap.
 */
class SceneView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    /** Where the logo should sit and what it must avoid, in this view's pixels. */
    class Geometry(
        val contentL: Float, val contentR: Float,
        val bandTop: Float, val bandBottom: Float,
        val avoid: FloatArray?,
    )

    private var scene: Scene? = null
    private var geometry: Geometry? = null
    private val soft = Paint(Paint.FILTER_BITMAP_FLAG)
    private val mid = Paint(Paint.FILTER_BITMAP_FLAG)
    private val sharp = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    val current: Scene? get() = scene

    fun show(scene: Scene?, geometry: Geometry) {
        this.scene = scene
        this.geometry = geometry
        rebuild()
    }

    fun relayout(geometry: Geometry) {
        this.geometry = geometry
        rebuild()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) = rebuild()

    private fun rebuild() {
        val s = scene
        val g = geometry
        if (s == null || g == null || width == 0) {
            listOf(soft, mid, sharp).forEach { it.shader = null }
            invalidate()
            return
        }
        val imgW = s.sharp.width.toFloat()
        val imgH = s.sharp.height.toFloat()
        val (scale, dx, dy) = if (s.bleed) {
            listOf(width / imgW, 0f, 0f) // bundled art: full width, from the top, as it was made
        } else {
            SceneFit.place(width.toFloat(), imgW, imgH, s.logo, g.contentL, g.contentR, g.bandTop, g.bandBottom, g.avoid).toList()
        }
        fun shaderFor(b: Bitmap): BitmapShader = BitmapShader(b, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP).apply {
            // Each layer is a different size; map all of them onto the same placement.
            setLocalMatrix(Matrix().apply {
                postScale(imgW / b.width * scale, imgH / b.height * scale)
                postTranslate(dx, dy)
            })
        }
        val h = height.toFloat()
        soft.shader = shaderFor(s.soft)
        // Sharp art: fully sharp through the whole band (the logo sits inside it), dissolving into the light blur
        // behind the favourites row, where the tiles cover the transition.
        sharp.shader = ComposeShader(shaderFor(s.sharp), fade(g.bandBottom, g.bandBottom + h * 0.12f), PorterDuff.Mode.DST_IN)
        // Light blur: carries on below that, then gives way to the heavy blur behind the rest of the grid.
        mid.shader = ComposeShader(shaderFor(s.mid), fade(g.bandBottom + h * 0.06f, g.bandBottom + h * 0.36f), PorterDuff.Mode.DST_IN)
        invalidate()
    }

    /** Opaque above [from], transparent below [to] (vertical). */
    private fun fade(from: Float, to: Float) =
        LinearGradient(0f, from, 0f, to, 0xFF000000.toInt(), 0x00000000, Shader.TileMode.CLAMP)

    override fun onDraw(canvas: Canvas) {
        if (scene == null) return
        val w = width.toFloat()
        val h = height.toFloat()
        canvas.drawRect(0f, 0f, w, h, soft)
        canvas.drawRect(0f, 0f, w, h, mid)
        canvas.drawRect(0f, 0f, w, h, sharp)
    }
}
