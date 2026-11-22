package com.ST.Hearth.inputs

import android.app.Activity
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.widget.TextView

/** Debug builds only: what "watching" a stand-in HDMI input looks like on the emulator. Back or Home returns. */
class DevInputActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val name = intent.getStringExtra(EXTRA_NAME) ?: "HDMI"
        val device = intent.getStringExtra(EXTRA_DEVICE)
        setContentView(TextView(this).apply {
            text = buildString {
                append(name)
                if (device != null) append("\n").append(device)
                append("\n\n(emulator stand-in for the TV's picture — press Back or Home)")
            }
            gravity = Gravity.CENTER
            textSize = 30f
            setTextColor(Color.WHITE)
            background = GradientDrawable(
                GradientDrawable.Orientation.TL_BR,
                intArrayOf(0xFF1B2A4A.toInt(), 0xFF3A1D4F.toInt(), 0xFF0F3B3A.toInt()),
            )
        })
    }

    companion object {
        const val EXTRA_NAME = "name"
        const val EXTRA_DEVICE = "device"
    }
}
