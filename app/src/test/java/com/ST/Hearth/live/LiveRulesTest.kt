package com.ST.Hearth.live

import org.junit.Assert.assertEquals
import org.junit.Test

class LiveRulesTest {
    private val kcbs = Channel(1, "2.1", "KCBS")
    private val knbc = Channel(2, "4.1", "KNBC")
    private val kabc = Channel(3, "7.1", "KABC")
    private val kttv = Channel(4, "11.1", "KTTV")
    private val kabc2 = Channel(5, "7.2", "LAFF")

    @Test
    fun withoutRecentsSortsByChannelNumber() {
        assertEquals(listOf(kcbs, knbc, kabc, kabc2, kttv), LiveRules.order(listOf(kttv, kabc2, kabc, knbc, kcbs), emptyList()))
    }

    @Test
    fun recentsComeFirstMostRecentFirst() {
        val ordered = LiveRules.order(listOf(kcbs, knbc, kabc, kttv), recents = listOf(4, 3))
        assertEquals(listOf(kttv, kabc, kcbs, knbc), ordered)
    }

    @Test
    fun unknownRecentIdsAreIgnored() {
        assertEquals(listOf(kcbs, knbc), LiveRules.order(listOf(knbc, kcbs), recents = listOf(99)))
    }

    @Test
    fun rememberMovesToFrontOnceAndCaps() {
        assertEquals(listOf(3L, 1L, 2L), LiveRules.remember(listOf(1, 2, 3), 3))
        val many = (1L..LiveRules.MAX_RECENTS).toList()
        assertEquals(LiveRules.MAX_RECENTS, LiveRules.remember(many, 100).size)
        assertEquals(100L, LiveRules.remember(many, 100).first())
    }
}
