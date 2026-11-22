package com.ST.Hearth.inputs

import android.content.Context
import android.content.Intent

/**
 * Debug builds only: when the device reports no HDMI inputs (the emulator), stand in for the BRAVIA's own list,
 * as it reported them on 2026-11-21 (HearthInputs log): HDMI 1 with the Sony UBP-X700 announced over HDMI-CEC,
 * HDMI 2, HDMI 3/ARC and HDMI 4. Sony reports every port as connected. Selecting one opens [DevInputActivity].
 */
object DevInputs {
    fun list(): List<HdmiInput> = listOf(
        HdmiInput("dev/HW1", "HDMI 1", "UBP-X700", connected = true, fake = true),
        HdmiInput("dev/HW2", "HDMI 2", null, connected = false, fake = true),
        HdmiInput("dev/HW3", "HDMI 3/ARC", null, connected = false, fake = true),
        HdmiInput("dev/HW4", "HDMI 4", null, connected = false, fake = true),
    )

    /** Shows a stand-in for the input's picture. Returns true when it handled [input]. */
    fun open(context: Context, input: HdmiInput): Boolean {
        context.startActivity(
            Intent(context, DevInputActivity::class.java)
                .putExtra(DevInputActivity.EXTRA_NAME, input.name)
                .putExtra(DevInputActivity.EXTRA_DEVICE, input.device)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        )
        return true
    }
}
