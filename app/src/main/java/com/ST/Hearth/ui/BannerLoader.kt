package com.ST.Hearth.ui

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.DisplayMetrics
import android.util.LruCache
import com.ST.Hearth.model.AppEntry
import java.util.concurrent.Executors

/** Artwork for one tile. [banner] true: [bitmap] is a 16:9 banner at tile size. false: the app icon, shown on [color]. */
class Art(val bitmap: Bitmap, val banner: Boolean, val color: Int)

/**
 * An app's banner prepared as the background (see SceneView): [sharp] at 960x540, a lightly blurred [mid] and a
 * heavily blurred [soft] copy, and where the logo sits inside the banner ([logo] as fractions l, t, r, b; null if
 * it couldn't be found, e.g. a photo banner). [bleed]: the art was bundled for the background, so it is drawn edge to
 * edge as it is, not fitted around a logo.
 */
class Scene(val sharp: Bitmap, val mid: Bitmap, val soft: Bitmap, val logo: FloatArray?, val bleed: Boolean = false) {
    val bytes: Int get() = sharp.byteCount + mid.byteCount + soft.byteCount
}

/** Decodes banners/icons off the main thread at the exact tile size and keeps them in a bounded cache. */
class BannerLoader(context: Context, private val tileW: Int, private val tileH: Int, private val iconSize: Int) {

    private val pm = context.packageManager
    private val assets = context.assets
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "hearth-art").apply { priority = Thread.NORM_PRIORITY - 1 } }
    private val pending = HashMap<String, MutableList<(Art) -> Unit>>()

    private val cache: LruCache<String, Art> = run {
        val memoryClassMb = context.getSystemService(ActivityManager::class.java)?.memoryClass ?: 64
        object : LruCache<String, Art>(memoryClassMb * 1024 * 1024 / 8) {
            override fun sizeOf(key: String, value: Art) = value.bitmap.byteCount
        }
    }

    fun cached(pkg: String): Art? = cache.get(pkg)

    /** Background scenes for the last two focused apps (2.2–8 MB each, depending on the banner's resolution). */
    private val scenes = LruCache<String, Scene>(2)
    private val scenePending = HashMap<String, MutableList<(Scene) -> Unit>>()

    /** Delivers [app]'s background scene on the main thread. */
    fun loadScene(app: AppEntry, onReady: (Scene) -> Unit) {
        scenes.get(app.pkg)?.let { onReady(it); return }
        scenePending[app.pkg]?.let { it += onReady; return }
        scenePending[app.pkg] = mutableListOf(onReady)
        worker.execute {
            val scene = try { decodeScene(app) } catch (_: Exception) { null }
            main.post {
                val callbacks = scenePending.remove(app.pkg).orEmpty()
                if (scene != null) {
                    scenes.put(app.pkg, scene)
                    callbacks.forEach { it(scene) }
                }
            }
        }
    }

    /**
     * The banner at the highest density the app ships (many include xxhdpi/xxxhdpi art the TV would otherwise
     * ignore), so the logo stays crisp when drawn large. Falls back to the normal banner.
     */
    private fun sharpBanner(cn: ComponentName): Drawable? = runCatching {
        val ai = pm.getActivityInfo(cn, 0)
        val resId = if (ai.banner != 0) ai.banner else ai.applicationInfo.banner
        if (resId == 0) null
        else pm.getResourcesForApplication(ai.applicationInfo).getDrawableForDensity(resId, DisplayMetrics.DENSITY_XXXHIGH, null)
    }.getOrNull()

    /** High-resolution background shipped with Hearth: assets/backgrounds/<package>.webp (or .png / .jpg). */
    private fun bundledBackground(pkg: String): Bitmap? {
        for (ext in BUNDLED_EXT) {
            val path = "backgrounds/$pkg.$ext"
            val bounds = android.graphics.BitmapFactory.Options().apply { inJustDecodeBounds = true }
            val found = runCatching { assets.open(path).use { android.graphics.BitmapFactory.decodeStream(it, null, bounds) } }
            if (found.isFailure || bounds.outWidth <= 0) continue
            var sample = 1
            while (bounds.outWidth / (sample * 2) >= SCENE_MAX_W) sample *= 2
            val opts = android.graphics.BitmapFactory.Options().apply { inSampleSize = sample }
            val bmp = runCatching { assets.open(path).use { android.graphics.BitmapFactory.decodeStream(it, null, opts) } }.getOrNull()
            if (bmp != null) return bmp
        }
        return null
    }

    private fun decodeScene(app: AppEntry): Scene {
        bundledBackground(app.pkg)?.let { art ->
            return Scene(art, blurred(art, MID_W, MID_H, radius = 2), blurred(art, SOFT_W, SOFT_H, radius = 3), null, bleed = true)
        }
        val cn = ComponentName(app.pkg, app.activity)
        val banner: Drawable? = sharpBanner(cn)
            ?: runCatching { pm.getActivityBanner(cn) }.getOrNull()
            ?: runCatching { pm.getApplicationBanner(app.pkg) }.getOrNull()
        val sharp: Bitmap
        val logo: FloatArray?
        if (banner != null) {
            // Render at the art's real pixel size (hi-res banners are often 1280+ wide), so large logos stay crisp.
            // Layered/vector banners have no single pixel size: give them 1280 px.
            val srcW = ((banner as? android.graphics.drawable.BitmapDrawable)?.bitmap?.width ?: SCENE_LAYERED_W).coerceIn(SCENE_W, SCENE_MAX_W)
            sharp = render(banner, srcW, srcW * 9 / 16)
            val small = Bitmap.createScaledBitmap(sharp, TRIM_W, TRIM_H, true)
            logo = LogoTrim.bounds(sample(small), TRIM_W, TRIM_H)?.let { b ->
                floatArrayOf(b[0] / TRIM_W.toFloat(), b[1] / TRIM_H.toFloat(), b[2] / TRIM_W.toFloat(), b[3] / TRIM_H.toFloat())
            }
            small.recycle()
        } else {
            // No banner: the icon, large, on a soft gradient of its own colour.
            val icon: Drawable = runCatching { pm.getActivityIcon(cn) }.getOrNull()
                ?: runCatching { pm.getApplicationIcon(app.pkg) }.getOrNull()
                ?: pm.defaultActivityIcon
            val probe = render(icon, 12, 12)
            val color = TileColor.from(sample(probe))
            probe.recycle()
            sharp = Bitmap.createBitmap(SCENE_W, SCENE_H, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(sharp)
            val paint = android.graphics.Paint().apply {
                shader = android.graphics.LinearGradient(0f, 0f, 0f, SCENE_H.toFloat(), lighten(color), color, android.graphics.Shader.TileMode.CLAMP)
            }
            canvas.drawRect(0f, 0f, SCENE_W.toFloat(), SCENE_H.toFloat(), paint)
            val size = SCENE_H * 42 / 100
            val l = (SCENE_W - size) / 2
            val t = (SCENE_H - size) / 2
            icon.setBounds(l, t, l + size, t + size)
            icon.draw(canvas)
            logo = floatArrayOf(l / SCENE_W.toFloat(), t / SCENE_H.toFloat(), (l + size) / SCENE_W.toFloat(), (t + size) / SCENE_H.toFloat())
        }
        return Scene(sharp, blurred(sharp, MID_W, MID_H, radius = 2), blurred(sharp, SOFT_W, SOFT_H, radius = 3), logo)
    }

    /** A small, box-blurred copy of [src] (the view scales it back up, which softens it further). */
    private fun blurred(src: Bitmap, w: Int, h: Int, radius: Int): Bitmap {
        val small = Bitmap.createScaledBitmap(src, w, h, true)
        val px = sample(small)
        small.recycle()
        return Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).apply {
            setPixels(BoxBlur.blur(px, w, h, radius, passes = 2), 0, w, 0, 0, w, h)
        }
    }

    private fun lighten(c: Int): Int {
        fun ch(v: Int) = (v + (255 - v) * 0.25f).toInt().coerceIn(0, 255)
        return (0xFF shl 24) or (ch((c shr 16) and 0xFF) shl 16) or (ch((c shr 8) and 0xFF) shl 8) or ch(c and 0xFF)
    }

    /** Delivers [app]'s art on the main thread: immediately if cached, otherwise once decoded. */
    fun load(app: AppEntry, onReady: (Art) -> Unit) {
        cache.get(app.pkg)?.let { onReady(it); return }
        val waiting = pending[app.pkg]
        if (waiting != null) { waiting += onReady; return }
        pending[app.pkg] = mutableListOf(onReady)
        worker.execute {
            val art = try { decode(app) } catch (_: Exception) { null }
            main.post {
                val callbacks = pending.remove(app.pkg).orEmpty()
                if (art != null) {
                    cache.put(app.pkg, art)
                    callbacks.forEach { it(art) }
                }
            }
        }
    }

    /** Drops every cached bitmap (memory pressure); tiles reload their art the next time they bind. */
    fun trim() {
        cache.evictAll()
        scenes.evictAll()
    }

    fun shutdown() = worker.shutdownNow()

    private fun decode(app: AppEntry): Art {
        val cn = ComponentName(app.pkg, app.activity)
        val banner: Drawable? = runCatching { pm.getActivityBanner(cn) }.getOrNull()
            ?: runCatching { pm.getApplicationBanner(app.pkg) }.getOrNull()
        if (banner != null) {
            val bmp = render(banner, tileW, tileH)
            val small = Bitmap.createScaledBitmap(bmp, 12, 12, true)
            val color = TileColor.from(sample(small))
            small.recycle()
            return Art(bmp, true, color)
        }
        val icon: Drawable = runCatching { pm.getActivityIcon(cn) }.getOrNull()
            ?: runCatching { pm.getApplicationIcon(app.pkg) }.getOrNull()
            ?: pm.defaultActivityIcon
        val bmp = render(icon, iconSize, iconSize)
        val small = Bitmap.createScaledBitmap(bmp, 12, 12, true)
        val color = TileColor.from(sample(small))
        small.recycle()
        return Art(bmp, false, color)
    }

    private fun render(d: Drawable, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, w, h)
        d.draw(Canvas(bmp))
        return bmp
    }

    private fun sample(b: Bitmap): IntArray = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }

    private companion object {
        val BUNDLED_EXT = listOf("webp", "png", "jpg")
        const val SCENE_W = 960
        const val SCENE_H = 540
        const val SCENE_MAX_W = 1920
        const val SCENE_LAYERED_W = 1280
        const val MID_W = 240
        const val MID_H = 135
        const val SOFT_W = 64
        const val SOFT_H = 36
        const val TRIM_W = 160
        const val TRIM_H = 90
    }
}
