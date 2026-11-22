package com.ST.Hearth.ui

import android.app.ActivityManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.Drawable
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import com.ST.Hearth.model.AppEntry
import java.util.concurrent.Executors

/**
 * Artwork for one tile. [banner] true: [bitmap] is a 16:9 banner at tile size and [blur] a tiny copy
 * used (upscaled) as the top-shelf backdrop. false: [bitmap] is the app icon, shown on [color].
 */
class Art(val bitmap: Bitmap, val banner: Boolean, val color: Int, val blur: Bitmap?)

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

    /** Large, sharp artwork for the shelf: only the few most recently focused apps are kept. */
    private val heroes = LruCache<String, Bitmap>(3) // about 0.9 MB each
    private val heroPending = HashMap<String, MutableList<(Bitmap) -> Unit>>()

    fun cachedHero(pkg: String): Bitmap? = heroes.get(pkg)

    /** Delivers [app]'s shelf artwork at [w]x[h] px on the main thread (banner, or icon on its colour). */
    fun loadHero(app: AppEntry, w: Int, h: Int, onReady: (Bitmap) -> Unit) {
        heroes.get(app.pkg)?.let { onReady(it); return }
        heroPending[app.pkg]?.let { it += onReady; return }
        heroPending[app.pkg] = mutableListOf(onReady)
        worker.execute {
            val bmp = try { decodeHero(app, w, h) } catch (_: Exception) { null }
            main.post {
                val callbacks = heroPending.remove(app.pkg).orEmpty()
                if (bmp != null) {
                    heroes.put(app.pkg, bmp)
                    callbacks.forEach { it(bmp) }
                }
            }
        }
    }

    private fun decodeHero(app: AppEntry, w: Int, h: Int): Bitmap {
        val cn = ComponentName(app.pkg, app.activity)
        val banner: Drawable? = runCatching { pm.getActivityBanner(cn) }.getOrNull()
            ?: runCatching { pm.getApplicationBanner(app.pkg) }.getOrNull()
        if (banner != null) return Feather.apply(render(banner, w, h))
        val icon: Drawable = runCatching { pm.getActivityIcon(cn) }.getOrNull()
            ?: runCatching { pm.getApplicationIcon(app.pkg) }.getOrNull()
            ?: pm.defaultActivityIcon
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val sample = render(icon, 12, 12)
        canvas.drawColor(TileColor.from(sample(sample)))
        sample.recycle()
        val size = h * 2 / 5
        icon.setBounds((w - size) / 2, (h - size) / 2, (w + size) / 2, (h + size) / 2)
        icon.draw(canvas)
        return Feather.apply(bmp)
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
    }
}
