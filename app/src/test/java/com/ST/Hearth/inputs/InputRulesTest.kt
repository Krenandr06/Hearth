package com.ST.Hearth.inputs

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InputRulesTest {

    private fun port(n: Int, custom: String? = null, connected: Boolean = false, hidden: Boolean = false) =
        RawInput("ext/HW${n + 1}", hdmi = true, parentId = null, label = "HDMI $n", customLabel = custom, hidden = hidden, connected = connected)

    @Test
    fun portsInHdmiOrderWithoutHiddenOrNonHdmi() {
        val raw = listOf(
            port(3), port(1), port(2, hidden = true),
            RawInput("tuner/1", hdmi = false, parentId = null, label = "TV", customLabel = null, hidden = false, connected = true),
        )
        assertEquals(listOf("HDMI 1", "HDMI 3"), InputRules.build(raw).map { it.name })
    }

    @Test
    fun customNameWins() {
        val built = InputRules.build(listOf(port(2, custom = "Switch")))
        assertEquals("Switch", built.single().name)
    }

    @Test
    fun cecChildGivesDeviceNameAndConnectedState() {
        val parent = port(2, custom = "Switch")
        val child = RawInput("ext/HW3/cec4", hdmi = true, parentId = parent.id, label = "Nintendo Switch", customLabel = null, hidden = false, connected = true)
        val built = InputRules.build(listOf(child, parent))
        assertEquals(1, built.size)
        assertEquals("Nintendo Switch", built[0].device)
        assertTrue(built[0].connected)
    }

    @Test
    fun deviceNameSameAsPortNameIsNotRepeated() {
        val parent = port(1, custom = "Roku")
        val child = RawInput("c", hdmi = true, parentId = parent.id, label = "Roku", customLabel = null, hidden = false, connected = false)
        val built = InputRules.build(listOf(parent, child)).single()
        assertNull(built.device)
        assertFalse(built.connected)
    }

    @Test
    fun blankLabelsFallBack() {
        val raw = RawInput("x", hdmi = true, parentId = null, label = " ", customLabel = "", hidden = false, connected = false)
        assertEquals("HDMI", InputRules.build(listOf(raw)).single().name)
        assertEquals(Int.MAX_VALUE, InputRules.portNumber(null))
        assertEquals(4, InputRules.portNumber("HDMI 4/ARC"))
    }

    @Test
    fun rawPortWithoutConnectedChildIsNotConnected() {
        val rawPort = port(1, connected = true)
        val built = InputRules.build(listOf(rawPort)).single()
        assertFalse(built.connected)
    }
}
