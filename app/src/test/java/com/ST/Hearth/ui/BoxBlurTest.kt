package com.ST.Hearth.ui

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class BoxBlurTest {

    @Test
    fun flatImageIsUnchanged() {
        val px = IntArray(12) { 0xFF336699.toInt() }
        assertArrayEquals(px, BoxBlur.blur(px, 4, 3, radius = 2, passes = 2))
    }

    @Test
    fun spreadsASinglePoint() {
        val w = 5
        val px = IntArray(w * w) { 0xFF000000.toInt() }
        px[12] = 0xFFFFFFFF.toInt() // centre
        val out = BoxBlur.blur(px, w, w, radius = 1, passes = 1)
        val centre = out[12] and 0xFF
        val neighbour = out[13] and 0xFF
        assertTrue(centre in 1..254)
        assertEquals(centre, neighbour)
        assertEquals(0, out[0] and 0xFF)
        assertEquals(px.size, out.size)
    }
}
