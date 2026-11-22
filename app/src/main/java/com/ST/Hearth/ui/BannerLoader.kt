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

/**
 * Artwork for one tile. [banner] true: [bitmap] is a 16:9 banner at tile size and [blur] a tiny copy
 * used (upscaled) as the top-shelf backdrop. false: [bitmap] is the app icon, shown on [color].
 */
class Art(val bitmap: Bitmap, val banner: Boolean, val color: Int, val blur: Bitmap?)

/** Shelf artwork: the trimmed, edge-faded logo (or an app icon, which is shown smaller). */
class Hero(val bitmap: Bitmap, val icon: Boolean) {
    val aspect: Float get() = bitmap.width.toFloat() / bitmap.height
}

/** Decodes banners/icons off the main thread at the exact tile size and keeps them in a bounded cache. */
class BannerLoader(context: Context, private val tileW: Int, private val tileH: Int, private val iconSize: Int) {

    private val pm = context.packageManager
    private val main = Handler(Looper.getMainLooper())
    private val worker = Executors.newSingleThreadExecutor { r -> Thread(r, "hearth-art").apply { priority = Thread.NORM_PRIORITY - 1 } }
    private val pending = HashMap<String, MutableList<(Art) -> Unit>>()

    private val cache: LruCache<String, Art> = run {
        val memoryClassMb = context.getSystemService(ActivityManager::class.java)?.memoryClass ?: 64
        object : LruCache<String, Art>(memoryClassMb * 1024 * 1024 / 8) {
            override fun sizeOf(key: String, value: Art) = value.bitmap.byteCount + (value.blur?.byteCount ?: 0)
        }
    }

    fun cached(pkg: String): Art? = cache.get(pkg)

    /** Large shelf artwork: the logo trimmed out of the banner (or the app icon). Only a few are kept. */
    private val heroes = LruCache<String, Hero>(3) // well under 1 MB each
    private val heroPending = HashMap<String, MutableList<(Hero) -> Unit>>()

    /** Delivers [app]'s shelf artwork on the main thread. */
    fun loadHero(app: AppEntry, onReady: (Hero) -> Unit) {
        heroes.get(app.pkg)?.let { onReady(it); return }
        heroPending[app.pkg]?.let { it += onReady; return }
        heroPending[app.pkg] = mutableListOf(onReady)
        worker.execute {
            val hero = try { decodeHero(app) } catch (_: Exception) { null }
            main.post {
                val callbacks = heroPending.remove(app.pkg).orEmpty()
                if (hero != null) {
                    heroes.put(app.pkg, hero)
                    callbacks.forEach { it(hero) }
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

    private fun decodeHero(app: AppEntry): Hero {
        val cn = ComponentName(app.pkg, app.activity)
        val banner: Drawable? = sharpBanner(cn)
            ?: runCatching { pm.getActivityBanner(cn) }.getOrNull()
            ?: runCatching { pm.getApplicationBanner(app.pkg) }.getOrNull()
        if (banner == null) {
            val icon: Drawable = runCatching { pm.getActivityIcon(cn) }.getOrNull()
                ?: runCatching { pm.getApplicationIcon(app.pkg) }.getOrNull()
                ?: pm.defaultActivityIcon
            return Hero(render(icon, ICON_PX, ICON_PX), icon = true)
        }
        // Decoded large for the sharp-banner case; only the trimmed logo is kept, the full render is recycled.
        val full = render(banner, BANNER_W, BANNER_H)
        val small = Bitmap.createScaledBitmap(full, TRIM_W, TRIM_H, true)
        val box = LogoTrim.bounds(sample(small), TRIM_W, TRIM_H)
        small.recycle()
        if (box == null) return Hero(Feather.apply(full), icon = false)
        // Map back to full size and keep a margin of background around the logo; that margin is what fades.
        val k = BANNER_W / TRIM_W
        val padX = ((box[2] - box[0]) * k * 0.10f + 8).toInt()
        val padY = ((box[3] - box[1]) * k * 0.16f + 8).toInt()
        val l = (box[0] * k - padX).coerceAtLeast(0)
        val t = (box[1] * k - padY).coerceAtLeast(0)
        val r = (box[2] * k + padX).coerceAtMost(BANNER_W)
        val b = (box[3] * k + padY).coerceAtMost(BANNER_H)
        val crop = Bitmap.createBitmap(full, l, t, r - l, b - t).copy(Bitmap.Config.ARGB_8888, true)
        full.recycle()
        val fx = (padX.toFloat() / crop.width).coerceIn(0.04f, 0.3f)
        val fy = (padY.toFloat() / crop.height).coerceIn(0.06f, 0.35f)
        return Hero(Feather.apply(crop, fx, fy, fx, fy), icon = false)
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
        heroes.evictAll()
    }

    fun shutdown() = worker.shutdownNow()

    private fun decode(app: AppEntry): Art {
        val cn = ComponentName(app.pkg, app.activity)
        val banner: Drawable? = runCatching { pm.getActivityBanner(cn) }.getOrNull()
            ?: runCatching { pm.getApplicationBanner(app.pkg) }.getOrNull()
        if (banner != null) {
            val bmp = render(banner, tileW, tileH)
            val small = Bitmap.createScaledBitmap(bmp, BLUR_W, BLUR_H, true)
            val px = sample(small)
            small.recycle()
            val blur = Bitmap.createBitmap(BLUR_W, BLUR_H, Bitmap.Config.ARGB_8888) // mutable on every API level
            blur.setPixels(BoxBlur.blur(px, BLUR_W, BLUR_H, radius = 3, passes = 2), 0, BLUR_W, 0, 0, BLUR_W, BLUR_H)
            return Art(bmp, true, TileColor.from(px), blur)
        }
        val icon: Drawable = runCatching { pm.getActivityIcon(cn) }.getOrNull()
            ?: runCatching { pm.getApplicationIcon(app.pkg) }.getOrNull()
            ?: pm.defaultActivityIcon
        val bmp = render(icon, iconSize, iconSize)
        val small = Bitmap.createScaledBitmap(bmp, 12, 12, true)
        val color = TileColor.from(sample(small))
        small.recycle()
        return Art(bmp, false, color, null)
    }

    private fun render(d: Drawable, w: Int, h: Int): Bitmap {
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        d.setBounds(0, 0, w, h)
        d.draw(Canvas(bmp))
        return bmp
    }

    private fun sample(b: Bitmap): IntArray = IntArray(b.width * b.height).also { b.getPixels(it, 0, b.width, 0, 0, b.width, b.height) }

    private companion object {
        const val BLUR_W = 64
        const val BLUR_H = 36
        const val BANNER_W = 960
        const val BANNER_H = 540
        const val TRIM_W = 160
        const val TRIM_H = 90
        const val ICON_PX = 256
    }
}
