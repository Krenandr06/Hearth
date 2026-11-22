package com.ST.Hearth.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LogoFitTest {

    @Test
    fun wideLogoFillsTheWidth() {
        // box 1000 x 200, logo 10:1 -> width-limited
        val (l, t, w, h) = LogoFit.place(0f, 0f, 1000f, 200f, aspect = 10f).toList()
        assertEquals(1000f, w, 0.01f)
        assertEquals(100f, h, 0.01f)
        assertEquals(0f, l, 0.01f)
        assertEquals(100f, t, 0.01f) // sits on the bottom of the box
    }

    @Test
    fun tallerLogoFillsTheHeight() {
        val (l, t, w, h) = LogoFit.place(0f, 0f, 1000f, 200f, aspect = 2f).toList()
        assertEquals(200f, h, 0.01f)
        assertEquals(400f, w, 0.01f)
        assertEquals(300f, l, 0.01f)
        assertEquals(0f, t, 0.01f)
    }

    @Test
    fun shrinksJustEnoughToClearTheClock() {
        val clock = floatArrayOf(750f, 0f, 1000f, 60f)
        val (l, t, w, h) = LogoFit.place(0f, 0f, 1000f, 200f, aspect = 3f, avoid = clock).toList()
        val clears = l + w <= 750f || t >= 60f
        assertTrue("logo must not run under the clock", clears)
        assertTrue("but stays large", h > 120f)
        assertEquals(200f, t + h, 0.01f)
    }

    @Test
    fun iconsCanBeCappedInHeight() {
        val (_, _, _, h) = LogoFit.place(0f, 0f, 1000f, 200f, aspect = 1f, maxHeightFraction = 0.6f).toList()
        assertEquals(120f, h, 0.01f)
    }
}
