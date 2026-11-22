package com.ST.Hearth.ui

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LogoTrimTest {

    private val bg = 0xFF102030.toInt()
    private val white = 0xFFFFFFFF.toInt()

    private fun banner(w: Int, h: Int, fill: (Int, Int) -> Int) = IntArray(w * h) { fill(it % w, it / w) }

    @Test
    fun findsLogoOnPlainBackground() {
        val px = banner(20, 10) { x, y -> if (x in 6..13 && y in 3..6) white else bg }
        assertArrayEquals(intArrayOf(6, 3, 14, 7), LogoTrim.bounds(px, 20, 10))
    }

    @Test
    fun verticalGradientBackgroundIsNotContent() {
        // background brightens top to bottom (like the Disney+ banner); logo in the middle
        val px = banner(20, 10) { x, y ->
            if (x in 5..14 && y in 4..5) white else (0xFF000000.toInt() or ((y * 25) shl 8) or (y * 25))
        }
        assertArrayEquals(intArrayOf(5, 4, 15, 6), LogoTrim.bounds(px, 20, 10))
    }

    @Test
    fun transparentBackgroundIsBackground() {
        val px = banner(12, 6) { x, y -> if (x in 3..8 && y in 2..3) white else 0 }
        assertArrayEquals(intArrayOf(3, 2, 9, 4), LogoTrim.bounds(px, 12, 6))
    }

    @Test
    fun plainOrFullBleedBannerKeepsWholeImage() {
        assertNull(LogoTrim.bounds(banner(10, 6) { _, _ -> bg }, 10, 6))
        // a "photo": every pixel differs from the edges -> keep the whole banner
        val photo = banner(160, 90) { x, y -> if (x == 0 || y == 0 || x == 159 || y == 89) bg else white }
        assertNull(LogoTrim.bounds(photo, 160, 90))
    }

    @Test
    fun singleStrayPixelsAreIgnored() {
        val px = banner(20, 10) { x, y -> if (x == 3 && y == 3) white else bg }
        assertNull(LogoTrim.bounds(px, 20, 10))
    }
}
