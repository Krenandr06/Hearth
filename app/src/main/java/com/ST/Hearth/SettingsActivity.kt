package com.ST.Hearth

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import com.ST.Hearth.apps.AppSource
import com.ST.Hearth.inputs.LiveTvProbe
import com.ST.Hearth.model.HomeLayout
import com.ST.Hearth.model.KeyValue
import com.ST.Hearth.model.LayoutStore

/** Hearth's tiny settings page: restore hidden apps, reset the layout, open the TV's Settings, version. */
class SettingsActivity : Activity() {

    private lateinit var store: LayoutStore
    private lateinit var rows: LinearLayout

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        val prefs = getSharedPreferences("layout", Context.MODE_PRIVATE)
        store = LayoutStore(object : KeyValue {
            override fun get(key: String): String? = prefs.getString(key, null)
            override fun put(values: Map<String, String?>) {
                val e = prefs.edit()
                values.forEach { (k, v) -> if (v == null) e.remove(k) else e.putString(k, v) }
                e.apply()
            }
        })
        rows = findViewById(R.id.rows)
        val version = runCatching { packageManager.getPackageInfo(packageName, 0).versionName }.getOrNull() ?: "?"
        findViewById<TextView>(R.id.version).text = getString(R.string.settings_version, version)
        build(focusIndex = 0)
    }

    private fun build(focusIndex: Int) {
        rows.removeAllViews()
        val arranged = HomeLayout.arrange(AppSource(this).load(), store.load())

        header(getString(R.string.settings_hidden))
        if (arranged.hidden.isEmpty()) {
            note(getString(R.string.settings_hidden_none))
        } else {
            for (app in arranged.hidden) {
                row(getString(R.string.settings_show, app.label)) {
                    val idx = focusableRows().indexOf(it)
                    store.save(HomeLayout.unhide(HomeLayout.arrange(AppSource(this).load(), store.load()), app.pkg))
                    build(focusIndex = idx)
                }
            }
        }

        header(null)
        row(getString(R.string.settings_reset)) { confirmReset() }
        row(getString(R.string.settings_live_tv)) { runLiveTvCheck() }
        row(getString(R.string.settings_tv)) {
            try {
                startActivity(Intent(Settings.ACTION_SETTINGS))
            } catch (_: Exception) {
                Toast.makeText(this, R.string.settings_tv_failed, Toast.LENGTH_SHORT).show()
            }
        }

        val focusables = focusableRows()
        (focusables.getOrNull(focusIndex.coerceAtMost(focusables.size - 1)) ?: focusables.firstOrNull())?.requestFocus()
    }

    /** Read-only: lists tuner inputs and readable channels (see LiveTvProbe). Runs off the main thread. */
    private fun runLiveTvCheck() {
        val dialog = AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setTitle(R.string.settings_live_tv)
            .setMessage(R.string.settings_live_tv_running)
            .setPositiveButton(R.string.settings_ok, null)
            .show()
        val app = applicationContext
        Thread {
            val result = LiveTvProbe.run(app)
            runOnUiThread { if (!isFinishing && dialog.isShowing) dialog.setMessage(result) }
        }.start()
    }

    private fun focusableRows(): List<View> = (0 until rows.childCount).map { rows.getChildAt(it) }.filter { it.isFocusable }

    private fun confirmReset() {
        AlertDialog.Builder(this, android.R.style.Theme_DeviceDefault_Dialog_Alert)
            .setMessage(R.string.settings_reset_confirm)
            .setPositiveButton(R.string.settings_reset_ok) { _, _ ->
                store.reset()
                build(focusIndex = 0)
            }
            .setNegativeButton(R.string.settings_cancel, null)
            .show()
    }

    private fun header(text: String?) {
        val v = TextView(this)
        v.setTextColor(getColor(R.color.text_dim))
        v.textSize = 14f
        v.setPadding(20.dp, 24.dp, 20.dp, 6.dp)
        v.text = text.orEmpty()
        rows.addView(v)
    }

    private fun note(text: String) {
        val v = TextView(this)
        v.setTextColor(getColor(R.color.text_dim))
        v.textSize = 17f
        v.setPadding(20.dp, 8.dp, 20.dp, 8.dp)
        v.text = text
        rows.addView(v)
    }

    private fun row(text: String, onClick: (View) -> Unit) {
        val v = LayoutInflater.from(this).inflate(R.layout.settings_row, rows, false) as TextView
        v.text = text
        v.setOnClickListener(onClick)
        rows.addView(v)
    }

    private val Int.dp get() = (this * resources.displayMetrics.density).toInt()
}
