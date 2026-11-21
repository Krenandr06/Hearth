package com.ST.Hearth.ui

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class TileColorTest {

    private fun channels(c: Int) = listOf((c shr 16) and 0xFF, (c shr 8) and 0xFF, c and 0xFF)

    @Test
    fun transparentIconFallsBackToNeutral() {
        assertEquals(0xFF2A2D35.toInt(), TileColor.from(IntArray(16)))
    }

    @Test
    fun brightColoursAreDarkenedForWhiteText() {
        val red = IntArray(4) { 0xFFFF0000.toInt() }
        assertEquals(listOf(150, 0, 0), channels(TileColor.from(red)))
        val white = IntArray(4) { 0xFFFFFFFF.toInt() }
        assertTrue(channels(TileColor.from(white)).all { it <= 150 })
    }

    @Test
    fun ignoresTranslucentPixels() {
        val px = intArrayOf(0xFF102030.toInt(), 0x10FFFFFF)
        assertEquals(listOf(0x10, 0x20, 0x30), channels(TileColor.from(px)))
    }
}
