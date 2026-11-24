package com.ST.Hearth.redirect

import android.accessibilityservice.AccessibilityService
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.SystemClock
import android.provider.Settings
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import com.ST.Hearth.MainActivity

/**
 * Makes the Home button open Hearth on TVs (Fire OS) that won't let another app be the default launcher.
 *
 * Two paths, because Fire OS doesn't always pass Home to accessibility services:
 * 1. Home key: caught and answered with Hearth directly (no flash of the stock launcher).
 * 2. The stock launcher's window appearing: Hearth is brought straight back over it.
 *
 * It only listens to window changes from the stock launcher packages (see res/xml/home_redirect.xml), reads no
 * screen content, and does nothing while switched off in Hearth's settings.
 */
class HomeRedirectService : AccessibilityService() {
    private var lastLaunch = 0L

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.keyCode != KeyEvent.KEYCODE_HOME || !isOn(this)) return false
        if (event.action == KeyEvent.ACTION_UP) openHearth()
        return true
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent) {
        if (event.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED || !isOn(this)) return
        val pkg = event.packageName?.toString() ?: return
        val cls = event.className?.toString().orEmpty()
        // Only the stock home screen itself, not dialogs or other screens the launcher package may show.
        if (pkg in STOCK_LAUNCHERS && cls.contains("Home", ignoreCase = true)) openHearth()
    }

    override fun onInterrupt() {}

    private fun openHearth() {
        val now = SystemClock.uptimeMillis()
        if (now - lastLaunch < DEBOUNCE_MS) return
        lastLaunch = now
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
        private const val DEBOUNCE_MS = 800L
        val STOCK_LAUNCHERS = setOf("com.amazon.tv.launcher")

        /** Hearth's own switch (default on). The system switch is [isServiceEnabled]. */
        fun isOn(context: Context): Boolean =
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_ON, true)

        fun setOn(context: Context, on: Boolean) {
            context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(KEY_ON, on).apply()
        }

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
