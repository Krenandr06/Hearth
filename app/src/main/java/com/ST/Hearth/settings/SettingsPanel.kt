package com.ST.Hearth.settings

import android.app.Activity
import android.app.AlertDialog
import android.content.Intent
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.ST.Hearth.R
import com.ST.Hearth.inputs.LiveTvProbe
import com.ST.Hearth.model.HomeLayout
import com.ST.Hearth.model.LayoutStore
import com.ST.Hearth.redirect.HomeRedirectService
import com.ST.Hearth.ui.Motion

/**
 * Hearth's settings, drawn over Home inside the same window: Back, open the TV's Settings, Live TV check,
 * change the default launcher, reset the layout (confirmed), hidden apps last, version. Opening fades the screen dark and raises the glass panel;
 * closing reverses it. No new window is created, so there's nothing to stutter.
 */
class SettingsPanel(
    private val activity: Activity,
    private val store: LayoutStore,
    /** Called after the saved layout changed (unhide, reset), so Home can rebuild. */
    private val onLayoutChanged: () -> Unit,
    /** Called once the panel has closed, so Home can put focus back. */
    private val onClosed: () -> Unit,
) {
    private val overlay: View = activity.findViewById(R.id.settingsOverlay)
    private val panel: View = activity.findViewById(R.id.panel)
    private val rows: LinearLayout = activity.findViewById(R.id.rows)
    private val hidden = ArrayList<Pair<String, String>>()
    private val density = activity.resources.displayMetrics.density

    val isOpen: Boolean get() = overlay.visibility == View.VISIBLE

    init {
        activity.findViewById<View>(R.id.back).setOnClickListener { close() }
        val version = runCatching { activity.packageManager.getPackageInfo(activity.packageName, 0).versionName }.getOrNull() ?: "?"
        activity.findViewById<TextView>(R.id.version).text = activity.getString(R.string.settings_version, version)
    }

    /** Opens with the current hidden apps as (package, label); Home already knows them, so nothing is queried. */
    fun open(hiddenApps: List<Pair<String, String>>) {
        if (isOpen) return
        hidden.clear()
        hidden += hiddenApps
        build(focusIndex = 0)
        overlay.animate().cancel()
        panel.animate().cancel()
        overlay.alpha = 0f
        overlay.visibility = View.VISIBLE
        overlay.animate().alpha(1f).setDuration(OPEN_MS).setInterpolator(Motion.EASE).start()
        panel.alpha = 0f
        panel.scaleX = 0.97f
        panel.scaleY = 0.97f
        panel.translationY = 18 * density
        panel.animate().alpha(1f).scaleX(1f).scaleY(1f).translationY(0f)
            .setStartDelay(60).setDuration(OPEN_MS + 40).setInterpolator(Motion.EASE).start()
    }

    /** Fades the panel and the dark away; [animate] false closes instantly (e.g. Home pressed). */
    fun close(animate: Boolean = true) {
        if (!isOpen) return
        overlay.animate().cancel()
        panel.animate().cancel()
        if (!animate) {
            overlay.visibility = View.GONE
            onClosed()
            return
        }
        panel.animate().alpha(0f).translationY(10 * density).scaleX(0.98f).scaleY(0.98f)
            .setStartDelay(0).setDuration(CLOSE_MS).setInterpolator(Motion.EASE).start()
        overlay.animate().alpha(0f).setDuration(CLOSE_MS).setInterpolator(Motion.EASE)
            .withEndAction { overlay.visibility = View.GONE }.start()
        onClosed()
    }

    private fun build(focusIndex: Int) {
        rows.removeAllViews()
        header(null)
        row(activity.getString(R.string.settings_tv)) {
            try {
                activity.startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(activity, R.string.settings_tv_failed, Toast.LENGTH_SHORT).show()
            }
        }
        row(activity.getString(R.string.settings_live_tv)) { runLiveTvCheck() }
        if (HomeRedirectService.isRelevant(activity)) redirectRow()
        appsKeyRow()
        row(activity.getString(R.string.settings_default_launcher)) { changeDefaultLauncher() }
        row(activity.getString(R.string.settings_reset)) { confirmReset() }
        header(activity.getString(R.string.settings_hidden))
        if (hidden.isEmpty()) {
            note(activity.getString(R.string.settings_hidden_none))
        } else {
            for ((pkg, label) in hidden.toList()) {
                row(activity.getString(R.string.settings_show, label)) {
                    val idx = focusableRows().indexOf(it)
                    store.save(HomeLayout.unhideSaved(store.load(), pkg))
                    hidden.removeAll { h -> h.first == pkg }
                    onLayoutChanged()
                    build(focusIndex = idx)
                }
            }
        }
        val focusables = focusableRows()
        (focusables.getOrNull(focusIndex.coerceAtMost(focusables.size - 1)) ?: focusables.firstOrNull())?.requestFocus()
    }

    /** Read-only: lists tuner inputs and readable channels (see LiveTvProbe). Runs off the main thread. */
    private fun runLiveTvCheck() {
        val dialog = AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.settings_live_tv)
            .setMessage(R.string.settings_live_tv_running)
            .setPositiveButton(R.string.settings_ok, null)
            .show()
        val app = activity.applicationContext
        Thread {
            val result = LiveTvProbe.run(app)
            activity.runOnUiThread { if (!activity.isFinishing && dialog.isShowing) dialog.setMessage(result) }
        }.start()
    }

    /**
     * Android doesn't let an app pick the default launcher for itself, so this opens the system's own chooser:
     * the Home-app settings page where present, else a Home intent (which asks which launcher to use once the
     * current default is cleared), else the TV's Settings.
     */
    private fun changeDefaultLauncher() {
        val attempts = listOf(
            Intent(Settings.ACTION_HOME_SETTINGS),
            Intent("android.settings.HOME_SETTINGS"),
            Intent(Settings.ACTION_SETTINGS),
        )
        for (intent in attempts) {
            try {
                activity.startActivity(intent)
                return
            } catch (_: Exception) {
            }
        }
        Toast.makeText(activity, R.string.settings_tv_failed, Toast.LENGTH_SHORT).show()
    }

    /** Fire OS only: the Home-button redirect. Set up opens Accessibility; once enabled it toggles On/Off. */
    private fun redirectRow() {
        fun label() = activity.getString(
            when {
                !HomeRedirectService.isServiceEnabled(activity) -> R.string.settings_redirect_setup
                HomeRedirectService.isOn(activity) -> R.string.settings_redirect_on
                else -> R.string.settings_redirect_off
            },
        )
        row(label()) { v ->
            if (!HomeRedirectService.isServiceEnabled(activity)) {
                HomeRedirectService.setOn(activity, true)
                openAccessibilitySettings()
            } else {
                HomeRedirectService.setOn(activity, !HomeRedirectService.isOn(activity))
                (v as TextView).text = label()
            }
        }
    }

    /**
     * The Apps button opens Hearth (optional, off by default). Active only once the service is on in the TV's
     * Accessibility settings and the option is on; Inactive opens Accessibility if the service is still off.
     */
    private fun appsKeyRow() {
        fun active() = HomeRedirectService.isServiceEnabled(activity) && HomeRedirectService.isAppsKeyOn(activity)
        fun label() = activity.getString(if (active()) R.string.settings_apps_key_on else R.string.settings_apps_key_off)
        row(label()) { v ->
            when {
                active() -> HomeRedirectService.setAppsKeyOn(activity, false)
                HomeRedirectService.isServiceEnabled(activity) -> HomeRedirectService.setAppsKeyOn(activity, true)
                else -> {
                    HomeRedirectService.setAppsKeyOn(activity, true)
                    openAccessibilitySettings()
                }
            }
            (v as TextView).text = label()
        }
    }

    /**
     * Opens the TV's Accessibility page so the viewer can turn on "Hearth remote buttons". Fire OS has its own
     * action for it, and both Fire OS and Android TV answer the standard action with a placeholder screen. Sony's
     * Accessibility page has no link of its own, so there the TV's Settings open with directions.
     */
    private fun openAccessibilitySettings() {
        val pm = activity.packageManager
        fun real(intent: Intent): Boolean {
            val info = pm.resolveActivity(intent, 0)?.activityInfo ?: return false
            return info.packageName !in PLACEHOLDER_PACKAGES && !info.name.contains("Dummy") && !info.name.contains("Stub")
        }
        val direct = listOf(Intent(AMAZON_ACCESSIBILITY), Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)).firstOrNull(::real)
        try {
            if (direct != null) {
                activity.startActivity(direct)
                Toast.makeText(activity, R.string.settings_redirect_how, Toast.LENGTH_LONG).show()
            } else {
                activity.startActivity(Intent(Settings.ACTION_SETTINGS))
                Toast.makeText(activity, R.string.settings_redirect_how_tv, Toast.LENGTH_LONG).show()
            }
        } catch (_: Exception) {
            Toast.makeText(activity, R.string.settings_tv_failed, Toast.LENGTH_SHORT).show()
        }
    }

    /** Back from the TV's Settings: redraw the rows so the redirect and Apps-button states are current. */
    fun refresh() {
        if (!isOpen) return
        val focused = focusableRows().indexOfFirst { it.isFocused }
        build(focusIndex = focused.coerceAtLeast(0))
    }

    private fun confirmReset() {
        AlertDialog.Builder(activity, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setMessage(R.string.settings_reset_confirm)
            .setPositiveButton(R.string.settings_reset_ok) { _, _ ->
                store.reset()
                hidden.clear()
                onLayoutChanged()
                build(focusIndex = 0)
            }
            .setNegativeButton(R.string.settings_cancel, null)
            .show()
    }

    private fun focusableRows(): List<View> = (0 until rows.childCount).map { rows.getChildAt(it) }.filter { it.isFocusable }

    private fun header(text: String?) {
        rows.addView(TextView(activity).apply {
            setTextColor(activity.getColor(R.color.text_dim))
            textSize = 14f
            setPadding(dp(20), dp(24), dp(20), dp(6))
            this.text = text.orEmpty()
        })
    }

    private fun note(text: String) {
        rows.addView(TextView(activity).apply {
            setTextColor(activity.getColor(R.color.text_dim))
            textSize = 17f
            setPadding(dp(20), dp(8), dp(20), dp(8))
            this.text = text
        })
    }

    private fun row(text: String, onClick: (View) -> Unit) {
        val v = LayoutInflater.from(activity).inflate(R.layout.settings_row, rows, false) as TextView
        v.text = text
        v.setOnClickListener(onClick)
        rows.addView(v)
    }

    private fun dp(v: Int) = (v * density).toInt()

    private companion object {
        const val OPEN_MS = 300L
        const val CLOSE_MS = 240L
        /** Fire OS's own link to its Accessibility page. */
        const val AMAZON_ACCESSIBILITY = "com.amazon.device.settings.action.ACCESSIBILITY"
        /** Google TV's placeholder that answers Settings actions a TV doesn't have. */
        val PLACEHOLDER_PACKAGES = setOf("com.google.android.tv.frameworkpackagestubs")
    }
}
