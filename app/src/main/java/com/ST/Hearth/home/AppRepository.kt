package com.ST.Hearth.home

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.os.Handler
import android.os.Looper
import android.util.LruCache
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import com.ST.Hearth.data.AppEntry
import com.ST.Hearth.ui.dominantAccent
import java.util.concurrent.Executors

/** Artwork and accent color for one app, ready to draw. */
class AppVisual(val image: ImageBitmap, val accent: Color, val isBanner: Boolean)

/**
 * Lists launchable apps, keeps them in memory, and refreshes on package changes.
 * Artwork is decoded off the main thread into a small cache (no image-loading library).
 */
class AppRepository(private val context: Context, private val onChange: (List<AppEntry>) -> Unit) {
    private val pm: PackageManager = context.packageManager
    private val io = Executors.newSingleThreadExecutor()
    private val main = Handler(Looper.getMainLooper())
    private val cache = LruCache<String, AppVisual>(64)
    private val refreshRunnable = Runnable { refresh() }

    private val receiver = object : BroadcastReceiver() {
        override fun onReceive(c: Context, i: Intent) {
            cache.evictAll()
            main.removeCallbacks(refreshRunnable)
            main.postDelayed(refreshRunnable, 300)
        }
    }

    fun start() {
        val f = IntentFilter().apply {
            addAction(Intent.ACTION_PACKAGE_ADDED)
            addAction(Intent.ACTION_PACKAGE_REMOVED)
            addAction(Intent.ACTION_PACKAGE_CHANGED)
            addAction(Intent.ACTION_PACKAGE_REPLACED)
            addDataScheme("package")
        }
        context.registerReceiver(receiver, f)
        refresh()
    }

    fun refresh() {
        io.execute {
            val list = query()
            main.post { onChange(list) }
        }
    }

    private fun query(): List<AppEntry> {
        fun find(category: String) = pm.queryIntentActivities(
            Intent(Intent.ACTION_MAIN).addCategory(category),
            PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
        )
        var found = find(Intent.CATEGORY_LEANBACK_LAUNCHER)
        if (found.isEmpty()) found = find(Intent.CATEGORY_LAUNCHER)
        return found
            .filter { it.activityInfo.packageName != context.packageName }
            .distinctBy { it.activityInfo.packageName }
            .map { AppEntry(it.activityInfo.packageName, it.loadLabel(pm).toString(), it.activityInfo.name) }
    }

    fun cached(pkg: String): AppVisual? = cache.get(pkg)

    /** Loads artwork; call from a background dispatcher. */
    fun loadVisual(app: AppEntry): AppVisual? {
        cache.get(app.pkg)?.let { return it }
        return runCatching {
            val cn = ComponentName(app.pkg, app.activity)
            val banner = pm.getActivityBanner(cn)
            val drawable = banner ?: pm.getActivityIcon(cn)
            val isBanner = banner != null
            val bmp: Bitmap = if (isBanner) drawable.toBitmap(320, 180) else drawable.toBitmap(160, 160)
            AppVisual(bmp.asImageBitmap(), dominantAccent(bmp), isBanner).also { cache.put(app.pkg, it) }
        }.getOrNull()
    }

    fun launch(app: AppEntry): Boolean {
        val intent = pm.getLeanbackLaunchIntentForPackage(app.pkg) ?: pm.getLaunchIntentForPackage(app.pkg)
            ?: return false
        return runCatching {
            context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }.isSuccess
    }

    fun isInstalled(pkg: String): Boolean =
        runCatching { pm.getPackageInfo(pkg, PackageManager.PackageInfoFlags.of(0)); true }.getOrDefault(false)
}
