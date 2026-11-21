package com.ST.Hearth.inputs

/** Debug builds only: stand-in HDMI inputs when the device reports none (the emulator), so the rail can be tested. */
object DevInputs {
    fun list(): List<HdmiInput> = listOf(
        HdmiInput("dev/HW2", "HDMI 1", null, connected = false, fake = true),
        HdmiInput("dev/HW3", "Switch", "Nintendo Switch", connected = true, fake = true),
        HdmiInput("dev/HW4", "HDMI 3", null, connected = false, fake = true),
    )
}
