package com.ST.Hearth.ui

import android.animation.ArgbEvaluator
import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffColorFilter
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.util.AttributeSet
import android.view.View
import kotlin.math.sin

/**
 * The home screen background: OLED black with a slowly drifting gradient of the focused app's two strongest colours,
 * and a small flame emblem (decorative) in the top-left corner.
 *
 * Kept cheap: the gradient is painted into a bitmap an eighth of the screen's size and drawn as one scaled picture,
 * redrawn only five times a second, never while keys are in use or the screen is dimmed or Home is hidden.
 */
class HearthView @JvmOverloads constructor(context: Context, attrs: AttributeSet? = null) : View(context, attrs) {

    private var accent = FIRE_DEFAULT
    private var accent2 = 0xFFFF4A2A.toInt()
    private var anim: ValueAnimator? = null
    private var driftStart = 0L
    private var pausedUntil = 0L
    private var dimmed = false

    private val bitmapPaint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG)

    /** How far the view overhangs the bottom of the screen (the part the page scroll reveals). */
    var overhangBottom = 0

    init {
        setLayerType(LAYER_TYPE_HARDWARE, null)
        isFocusable = false
        importantForAccessibility = IMPORTANT_FOR_ACCESSIBILITY_NO
    }

    private val tick = object : Runnable {
        override fun run() {
            // The gradient drifts so slowly that five redraws a second look smooth.
            if (!dimmed && SystemClock.uptimeMillis() >= pausedUntil) invalidate()
            postDelayed(this, 200L)
        }
    }

    /** Holds the drift for [ms]: no redraws competing with navigation. Call on every key press. */
    fun pauseDrift(ms: Long) {
        pausedUntil = SystemClock.uptimeMillis() + ms
    }

    /** While dimmed nothing redraws: the screen is a still image under the dark veil. */
    fun setDimmed(value: Boolean) {
        dimmed = value
        if (!value) invalidate()
    }

    /** Starts the drift (call when Home is showing). */
    fun start() {
        removeCallbacks(tick)
        if (driftStart == 0L) driftStart = SystemClock.uptimeMillis()
        post(tick)
    }

    /** Stops it (Home hidden: nothing should tick while another app is in front). */
    fun stop() {
        removeCallbacks(tick)
    }

    override fun onDetachedFromWindow() {
        removeCallbacks(tick)
        gradBmp?.recycle()
        gradBmp = null
        emblem?.recycle()
        emblem = null
        super.onDetachedFromWindow()
    }

    /**
     * Eases the colours to the focused app's palette: [primary] and a clearly different [secondary]. Null (a white or
     * grey logo) gives a warm fire colour; a missing secondary is the primary turned a little around the colour wheel.
     */
    fun setPalette(primary: Int?, secondary: Int?) {
        val t1 = if (primary == null) FIRE_DEFAULT else glow(primary)
        val t2 = if (secondary != null) glow(secondary) else turn(t1, 40f)
        if (t1 == accent && t2 == accent2 && anim == null) return
        anim?.cancel()
        val from1 = accent
        val from2 = accent2
        val eval = ArgbEvaluator()
        anim = ValueAnimator.ofFloat(0f, 1f).apply {
            duration = 600
            interpolator = Motion.EASE
            addUpdateListener {
                val f = it.animatedFraction
                accent = eval.evaluate(f, from1, t1) as Int
                accent2 = eval.evaluate(f, from2, t2) as Int
                invalidate()
            }
            start()
        }
    }

    private fun turn(c: Int, degrees: Float): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(c, hsv)
        hsv[0] = (hsv[0] + degrees + 360f) % 360f
        return Color.HSVToColor(hsv)
    }

    private fun glow(c: Int): Int {
        val hsv = FloatArray(3)
        Color.colorToHSV(c, hsv)
        if (hsv[1] < 0.22f) return FIRE_DEFAULT
        hsv[1] = hsv[1].coerceIn(0.55f, 0.95f)
        hsv[2] = 1f
        return Color.HSVToColor(hsv)
    }

    override fun onDraw(canvas: Canvas) {
        val w = width.toFloat()
        val screenH = (height - overhangBottom).toFloat()
        if (w == 0f || screenH <= 0f) return
        canvas.drawColor(Color.BLACK) // OLED black everywhere outside the gradient
        drawGradient(canvas, w, screenH)
        drawIcon(canvas)
    }

    private var gradBmp: Bitmap? = null
    private var gradCanvas: Canvas? = null

    /**
     * Three soft blobs of the app's colours drifting slowly (periods of 30-60 s) over the black. They are painted into
     * a bitmap an eighth of the screen's size (a few thousand pixels, nothing for the CPU) and the view draws that as
     * a single scaled picture: one texture draw per frame instead of three full-screen gradient shaders.
     */
    private fun drawGradient(canvas: Canvas, w: Float, h: Float) {
        if (driftStart == 0L) driftStart = SystemClock.uptimeMillis()
        val k = 8
        val bw = (width / k).coerceAtLeast(1)
        val bh = (height / k).coerceAtLeast(1)
        var bmp = gradBmp
        if (bmp == null || bmp.width != bw || bmp.height != bh) {
            bmp?.recycle()
            bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888)
            gradBmp = bmp
            gradCanvas = Canvas(bmp)
        }
        val g = gradCanvas!!
        g.drawColor(Color.BLACK)
        g.save()
        g.scale(1f / k, 1f / k)
        val t = (SystemClock.uptimeMillis() - driftStart) / 1000.0
        fun wave(period: Double, phase: Double = 0.0) = sin(2.0 * Math.PI * t / period + phase).toFloat()
        fun blob(cx: Float, cy: Float, r: Float, color: Int, a: Int) {
            fill.shader = RadialGradient(cx, cy, r, intArrayOf(withAlpha(color, a), withAlpha(color, a / 3), withAlpha(color, 0)),
                floatArrayOf(0f, 0.5f, 1f), Shader.TileMode.CLAMP)
            g.drawRect(0f, 0f, w, height.toFloat(), fill)
        }
        blob(w * (0.28f + 0.12f * wave(37.0)), h * (0.32f + 0.10f * wave(29.0, 1.3)), h * 0.95f, accent, 95)
        blob(w * (0.74f + 0.10f * wave(43.0, 2.1)), h * (0.48f + 0.12f * wave(53.0)), h * 0.90f, accent2, 80)
        blob(w * (0.50f + 0.22f * wave(61.0, 0.7)), h * (1.0f + 0.05f * wave(47.0)), h * 0.95f, blend(accent, accent2, 0.5f), 70)
        fill.shader = null
        g.restore()
        canvas.drawBitmap(bmp, null, RectF(0f, 0f, w, height.toFloat()), bitmapPaint)
    }

    private var emblem: Bitmap? = null
    private var emblemPx = 0

    /**
     * The flame: a bold silhouette with a flame cut out of its belly. Its outline comes from a Vecteezy vector
     * ("Fire icon Engraving clipart"), read from the EPS's path data (one closed contour of 18 curves) and scaled into
     * the unit square. Rendered once per size.
     */
    private fun emblemBitmap(px: Int): Bitmap {
        emblem?.let { if (emblemPx == px) return it }
        emblem?.recycle()
        val bmp = Bitmap.createBitmap(px, px, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.scale(px.toFloat(), px.toFloat())
        val flame = Path().apply {
            fillType = Path.FillType.EVEN_ODD
            moveTo(0.7481f, 0.4565f)
            cubicTo(0.7007f, 0.4978f, 0.6254f, 0.4619f, 0.6392f, 0.3971f)
            cubicTo(0.6452f, 0.3528f, 0.6621f, 0.3107f, 0.6653f, 0.2658f)
            cubicTo(0.6744f, 0.1664f, 0.6255f, 0.0648f, 0.5522f, 0.0000f)
            cubicTo(0.5052f, 0.2131f, 0.2732f, 0.2887f, 0.1539f, 0.4508f)
            cubicTo(-0.0025f, 0.6621f, 0.1545f, 0.9633f, 0.4029f, 1.0000f)
            cubicTo(0.2512f, 0.8274f, 0.3744f, 0.6527f, 0.4960f, 0.5083f)
            cubicTo(0.5026f, 0.5271f, 0.4968f, 0.5459f, 0.4927f, 0.5644f)
            cubicTo(0.4808f, 0.6116f, 0.4712f, 0.6602f, 0.4802f, 0.7089f)
            cubicTo(0.4882f, 0.7678f, 0.5403f, 0.8315f, 0.6052f, 0.8157f)
            cubicTo(0.6495f, 0.8057f, 0.6603f, 0.7687f, 0.6623f, 0.7298f)
            cubicTo(0.7481f, 0.7991f, 0.7156f, 0.9290f, 0.6500f, 0.9996f)
            cubicTo(0.7611f, 0.9749f, 0.8566f, 0.8476f, 0.8943f, 0.7446f)
            cubicTo(0.9408f, 0.6072f, 0.8653f, 0.4673f, 0.7971f, 0.3512f)
            cubicTo(0.7893f, 0.3896f, 0.7786f, 0.4299f, 0.7481f, 0.4565f)
            close()
        }
        val p = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; color = Color.WHITE }
        c.drawPath(flame, p)
        emblem = bmp
        emblemPx = px
        return bmp
    }

    /** The small, decorative flame emblem in the top-left corner, in the same spot as the clock is at the right. */
    private fun drawIcon(canvas: Canvas) {
        val d = resources.displayMetrics.density
        val size = (69 * d).toInt() // 1.5 x the first 46dp icon
        val left = 67.5f * d - 0.5f * size // centred over the Inputs column (cards run 20-115dp across)
        val top = 27 * d - 0.02f * size // the flame's tip (2% down) at the TV-safe margin
        val dst = RectF(left, top, left + size, top + size)
        bitmapPaint.colorFilter = PorterDuffColorFilter(withAlpha(blend(accent, Color.WHITE, 0.15f), 215), PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(emblemBitmap(size), null, dst, bitmapPaint)
        bitmapPaint.colorFilter = null
    }

    private fun withAlpha(c: Int, a: Int) = (c and 0x00FFFFFF) or (a.coerceIn(0, 255) shl 24)

    private fun blend(a: Int, b: Int, t: Float) = Color.rgb(
        (Color.red(a) + (Color.red(b) - Color.red(a)) * t).toInt(),
        (Color.green(a) + (Color.green(b) - Color.green(a)) * t).toInt(),
        (Color.blue(a) + (Color.blue(b) - Color.blue(a)) * t).toInt(),
    )

    private companion object {
        val FIRE_DEFAULT = 0xFFFF8A2A.toInt()
    }
}
