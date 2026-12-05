package com.ST.Hearth.redirect

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.AccessibilityServiceInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.ST.Hearth.MainActivity

/**
 * Makes the remote's Home button (Fire OS) and, optionally, its Apps button open Hearth.
 *
 * Apps button: Android TV sends its "all apps" request only to the TV's built-in launcher, never to the default
 * one; with that launcher disabled (the Sony BRAVIA), the button does nothing. When the viewer turns this on in
 * Hearth's settings, the service asks for key events, takes only the Apps key, and opens Hearth. Every other key
 * goes straight back to the system untouched and isn't kept. While it's off, the service asks for no keys.
 *
 * Home button, on TVs (Fire OS) that won't let another app be the default launcher:
 *
 * Fire OS gives other apps no Home signal (the key never reaches accessibility services, and its Home
 * broadcast needs an Amazon-only permission), so Hearth watches for the stock home screen coming to the front
 * and brings itself back over it. Two exceptions:
 * - Fire OS shows its Settings inside the stock launcher, reached through com.amazon.tv.settings.v2. When the
 *   stock home screen follows a Settings window, it's left alone; the next time it comes forward (the user
 *   leaving Settings), Hearth returns.
 * - When the TV has just booted, Hearth is opened once as the service starts.
 *
 * After Home, Android holds other apps' launches for about 5 s (the app-switch guard) and only runs a held
 * launch when something else starts an activity. So while the stock home screen stays in front, the launch is
 * retried just after the guard lifts.
 *
 * It sees only which app's window is in front (package and class names), reads no screen content, and does
 * nothing while both options are switched off in Hearth's settings.
 */
class HomeRedirectService : AccessibilityService() {
    private val handler = Handler(Looper.getMainLooper())
    private var onStockHome = false
    /** The stock launcher is showing Fire OS Settings: don't redirect. */
    private var inStockSettings = false
    private var lastSettingsWindow = 0L
    private val retry = Runnable { if (onStockHome && !inStockSettings && isOn(this)) launch() }
    private val prefsChanged = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        if (key == KEY_APPS_KEY) applyKeyFilter()
    }

    override fun onServiceConnected() {
        prefs(this).registerOnSharedPreferenceChangeListener(prefsChanged)
        applyKeyFilter()
        if (SystemClock.elapsedRealtime() < BOOT_WINDOW_MS && isRelevant(this) && isOn(this)) launch()
    }

    /** Ask for key events only while the Apps-button option is on. */
    private fun applyKeyFilter() {
        val info = serviceInfo ?: return
        val want = isAppsKeyOn(this)
        val has = info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS != 0
        if (want == has) return
        info.flags = if (want) {
            info.flags or AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS
        } else {
            info.flags and AccessibilityServiceInfo.FLAG_REQUEST_FILTER_KEY_EVENTS.inv()
        }
        serviceInfo = info
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_ALL_APPS || !isAppsKeyOn(this)) return false
        // Take both halves so the system's own (dead-end) Apps handling never runs; open Hearth on release.
        if (event.action == KeyEvent.ACTION_UP && !event.isCanceled) launch()
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString().orEmpty()
        when {
            pkg in STOCK_LAUNCHERS -> {
                // Only the stock home screen itself, not dialogs or other screens the launcher package may show.
                if (!cls.contains("Home", ignoreCase = true)) return
                // Right after a Settings window: this is Settings. Later: the user left Settings (Back or Home).
                val fromSettings = SystemClock.uptimeMillis() - lastSettingsWindow < SETTINGS_HANDOFF_MS
                if (inStockSettings && !fromSettings) {
                    inStockSettings = false
                    onStockHome = false
                }
                if (fromSettings) inStockSettings = true
                if (onStockHome || inStockSettings || !isOn(this)) {
                    onStockHome = true
                    return
                }
                onStockHome = true
                launch()
                RETRY_MS.forEach { handler.postDelayed(retry, it) }
            }
            pkg in STOCK_SETTINGS -> {
                lastSettingsWindow = SystemClock.uptimeMillis()
                inStockSettings = true
                handler.removeCallbacks(retry)
            }
            pkg.startsWith("android") || pkg == "com.android.systemui" -> {}
            else -> {
                // A real app came forward (Hearth, or one picked from the stock home): reset.
                onStockHome = false
                inStockSettings = false
                handler.removeCallbacks(retry)
            }
        }
    }

    override fun onInterrupt() {}

    override fun onDestroy() {
        handler.removeCallbacks(retry)
        prefs(this).unregisterOnSharedPreferenceChangeListener(prefsChanged)
        super.onDestroy()
    }

    private fun launch() {
        startActivity(
            Intent(this, MainActivity::class.java)
                .setAction(Intent.ACTION_MAIN)
                .addCategory(Intent.CATEGORY_HOME)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED),
        )
    }

    companion object {
        private const val PREFS = "home_redirect"
        private const val KEY_ON = "on"
        private const val KEY_APPS_KEY = "apps_key"
        /** Just after Android's 5 s app-switch guard, then once more in case the TV was slow. */
        private val RETRY_MS = longArrayOf(5_200L, 6_500L)
        /** The service starting this soon after boot means the TV just turned on: open Hearth. */
        private const val BOOT_WINDOW_MS = 3 * 60_000L
        /** Fire OS Settings windows hand over to the stock launcher within this long. */
        private const val SETTINGS_HANDOFF_MS = 3_000L
        val STOCK_SETTINGS = setOf("com.amazon.tv.settings.v2")
        val STOCK_LAUNCHERS = setOf("com.amazon.tv.launcher")

        /** Hearth's own switch (default on). The system switch is [isServiceEnabled]. */
        fun isOn(context: Context): Boolean = prefs(context).getBoolean(KEY_ON, true)

        fun setOn(context: Context, on: Boolean) {
            prefs(context).edit().putBoolean(KEY_ON, on).apply()
        }

        /** Whether the Apps button opens Hearth (default off: it means taking key events). */
        fun isAppsKeyOn(context: Context): Boolean = prefs(context).getBoolean(KEY_APPS_KEY, false)

        fun setAppsKeyOn(context: Context, on: Boolean) {
            prefs(context).edit().putBoolean(KEY_APPS_KEY, on).apply()
        }

        private fun prefs(context: Context): SharedPreferences =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

        /** Whether the TV's accessibility settings have this service turned on. */
        fun isServiceEnabled(context: Context): Boolean {
            val me = ComponentName(context, HomeRedirectService::class.java)
            val enabled = Settings.Secure.getString(context.contentResolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)
                ?: return false
            return enabled.split(':').any { ComponentName.unflattenFromString(it) == me }
        }

        /** Whether this TV has a stock launcher to redirect from (Fire OS); elsewhere the row isn't shown. */
        fun isRelevant(context: Context): Boolean =
            STOCK_LAUNCHERS.any { runCatching { context.packageManager.getPackageInfo(it, 0) }.isSuccess }
    }
}
