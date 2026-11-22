package com.ST.Hearth.apps

import android.app.ActivityOptions
import android.content.ActivityNotFoundException
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.LauncherApps
import android.content.pm.PackageManager
import android.os.Handler
import android.os.Looper
import android.os.UserHandle
import android.view.View
import com.ST.Hearth.model.AppEntry

/** Finds launchable TV apps and starts them. No permissions: `<queries>` in the manifest grants visibility. */
class AppSource(private val context: Context) {

    private val pm: PackageManager = context.packageManager

    /** Every package with a TV-launcher or launcher activity, once each, preferring the TV entry. Excludes Hearth. */
    fun load(): List<AppEntry> {
        val byPkg = LinkedHashMap<String, AppEntry>()
        for ((category, leanback) in listOf(Intent.CATEGORY_LEANBACK_LAUNCHER to true, Intent.CATEGORY_LAUNCHER to false)) {
            val query = Intent(Intent.ACTION_MAIN).addCategory(category)
            for (ri in pm.queryIntentActivities(query, 0)) {
                val ai = ri.activityInfo ?: continue
                if (ai.packageName == context.packageName || byPkg.containsKey(ai.packageName)) continue
                val label = ri.loadLabel(pm)?.toString()?.trim().orEmpty().ifEmpty { ai.packageName }
                byPkg[ai.packageName] = AppEntry(ai.packageName, label, ai.name, leanback)
            }
        }
        for (fake in DevApps.list()) byPkg.putIfAbsent(fake.pkg, fake)
        return byPkg.values.toList()
    }

    /** Starts [app]; returns false (and starts nothing) when it can no longer be launched. */
    fun launch(app: AppEntry, from: View?): Boolean {
        if (DevApps.owns(app.pkg)) return DevApps.open(context, app)
        val category = if (app.leanback) Intent.CATEGORY_LEANBACK_LAUNCHER else Intent.CATEGORY_LAUNCHER
        val intent = Intent(Intent.ACTION_MAIN)
            .addCategory(category)
            .setComponent(ComponentName(app.pkg, app.activity))
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val options = from?.let { ActivityOptions.makeScaleUpAnimation(it, 0, 0, it.width, it.height).toBundle() }
        return try {
            context.startActivity(intent, options)
            true
        } catch (_: ActivityNotFoundException) {
            false
        } catch (_: SecurityException) {
            false
        }
    }

    /**
     * Calls [onChange] (debounced, on the main thread) whenever a package is added, removed, changed,
     * enabled or disabled. Uses LauncherApps, so no broadcast receiver or permission is needed.
     */
    fun watch(onChange: () -> Unit): AutoCloseable {
        val la = context.getSystemService(LauncherApps::class.java)
        val handler = Handler(Looper.getMainLooper())
        val fire = Runnable(onChange)
        fun poke() {
            handler.removeCallbacks(fire)
            handler.postDelayed(fire, 300)
        }
        val cb = object : LauncherApps.Callback() {
            override fun onPackageRemoved(packageName: String?, user: UserHandle?) = poke()
            override fun onPackageAdded(packageName: String?, user: UserHandle?) = poke()
            override fun onPackageChanged(packageName: String?, user: UserHandle?) = poke()
            override fun onPackagesAvailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = poke()
            override fun onPackagesUnavailable(packageNames: Array<out String>?, user: UserHandle?, replacing: Boolean) = poke()
        }
        la?.registerCallback(cb, handler)
        return AutoCloseable {
            handler.removeCallbacks(fire)
            la?.unregisterCallback(cb)
        }
    }
}
