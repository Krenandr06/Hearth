package com.ST.Hearth.inputs

/** One rail entry: an HDMI input with the viewer's name for it and, via HDMI-CEC, the connected device's name. */
data class HdmiInput(
    val id: String,
    val name: String,
    val device: String?,
    val connected: Boolean,
    /** Debug-build stand-in (emulator has no inputs); never present in release builds. */
    val fake: Boolean = false,
)

/** What the system reports about one TV input, reduced to what the rail needs (keeps [InputRules] testable). */
data class RawInput(
    val id: String,
    val hdmi: Boolean,
    val parentId: String?,
    val label: String?,
    val customLabel: String?,
    val hidden: Boolean,
    val connected: Boolean,
)

object InputRules {

    /**
     * HDMI ports (inputs without a parent) the viewer hasn't hidden, in HDMI-number order. HDMI-CEC devices show
     * up as child inputs of their port: they lend the port their name and their connected state.
     */
    fun build(raw: List<RawInput>): List<HdmiInput> {
        val children = raw.filter { it.parentId != null }.groupBy { it.parentId }
        return raw.asSequence()
            .filter { it.hdmi && it.parentId == null && !it.hidden }
            .sortedWith(compareBy<RawInput> { portNumber(it.label) }.thenBy { it.id })
            .map { port ->
                val kids = children[port.id].orEmpty()
                val name = port.customLabel.clean() ?: port.label.clean() ?: "HDMI"
                val device = kids.firstNotNullOfOrNull { it.customLabel.clean() ?: it.label.clean() }?.takeIf { it != name }
                HdmiInput(port.id, name, device, port.connected || kids.any { it.connected })
            }
            .toList()
    }

    /** "HDMI 2" -> 2; labels without a number sort last. */
    fun portNumber(label: String?): Int = label?.let { Regex("(\\d+)").find(it)?.value?.toIntOrNull() } ?: Int.MAX_VALUE

    private fun String?.clean(): String? = this?.trim()?.takeIf { it.isNotEmpty() }
}
