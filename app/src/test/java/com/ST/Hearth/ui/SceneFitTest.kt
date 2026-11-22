package com.ST.Hearth.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SceneFitTest {
    // 1920-wide screen, 960x540 banner, content 360..1824, band 32..478 (top of screen to favourites row)
    private fun place(logo: FloatArray?, avoid: FloatArray? = null) =
        SceneFit.place(1920f, 960f, 540f, logo, 360f, 1824f, 32f, 478f, avoid)

    private fun logoRect(p: FloatArray, logo: FloatArray) = floatArrayOf(
        p[1] + logo[0] * 960 * p[0], p[2] + logo[1] * 540 * p[0], p[1] + logo[2] * 960 * p[0], p[2] + logo[3] * 540 * p[0],
    )

    @Test
    fun logoIsCentredInTheBandAboveTheFavourites() {
        val logo = floatArrayOf(0.3f, 0.4f, 0.7f, 0.6f)
        val r = logoRect(place(logo), logo)
        assertEquals((360f + 1824f) / 2, (r[0] + r[2]) / 2, 0.5f)
        assertEquals((32f + 478f) / 2, (r[1] + r[3]) / 2, 0.5f)
    }

    @Test
    fun tallLogoShrinksToFitTheBand() {
        val logo = floatArrayOf(0.25f, 0.1f, 0.75f, 0.9f) // 80% of the banner's height
        val r = logoRect(place(logo), logo)
        assertTrue(r[3] - r[1] <= (478f - 32f) * 0.86f + 0.5f)
    }

    @Test
    fun smallLogoGrowsButNotPastTheCap() {
        val logo = floatArrayOf(0.45f, 0.45f, 0.55f, 0.55f)
        assertEquals(2f * SceneFit.MAX_GROW, place(logo)[0], 0.001f)
    }

    @Test
    fun staysClearOfTheClock() {
        val logo = floatArrayOf(0.1f, 0.3f, 0.9f, 0.7f) // wide wordmark
        val clock = floatArrayOf(1500f, 40f, 1880f, 130f)
        val p = place(logo, clock)
        val r = logoRect(p, logo)
        assertTrue(r[2] <= 1500f || r[1] >= 130f)
        assertTrue("lowered rather than shrunk much: still wide", r[2] - r[0] > 1100f)
        assertTrue("never below the favourites row", r[3] <= 478.5f)
    }

    @Test
    fun unknownLogoIsTreatedAsCentred() {
        val p = place(null)
        assertTrue(p[0] > 0f)
    }
}
