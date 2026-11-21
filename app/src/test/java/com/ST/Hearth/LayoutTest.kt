package com.ST.Hearth

import com.ST.Hearth.data.AppEntry
import com.ST.Hearth.data.Layout
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class LayoutTest {
    private val apps = listOf("c", "a", "b", "d").map { AppEntry(it, it.uppercase(), "$it.Main") }
    private fun Layout.names() = display(apps).map { it.pkg }

    @Test fun firstRunShowsEverythingAlphabetically() {
        assertEquals(listOf("a", "b", "c", "d"), Layout().names())
    }

    @Test fun hiddenAppsAreNotShown() {
        assertEquals(listOf("a", "c", "d"), Layout().toggleHidden("b").names())
    }

    @Test fun pinnedComeFirst() {
        assertEquals(listOf("c", "a", "b", "d"), Layout().togglePinned("c", apps).names())
    }

    @Test fun movingReordersWithinTheGroup() {
        val l = Layout().move("a", 2, apps)
        assertEquals(listOf("b", "c", "a", "d"), l.names())
    }

    @Test fun movingClampsAtTheEnds() {
        assertEquals(Layout().names(), Layout().move("a", -3, apps).names())
        assertEquals(listOf("a", "b", "d", "c"), Layout().move("c", 9, apps).names())
    }

    @Test fun pinnedAppsDoNotMixWithUnpinned() {
        val l = Layout().togglePinned("d", apps).togglePinned("b", apps)
        assertEquals(listOf("d", "b", "a", "c"), l.names())
        assertEquals(listOf("b", "d", "a", "c"), l.move("d", 5, apps).names())
    }

    @Test fun unpinRestoresNormalGroup() {
        val l = Layout().togglePinned("c", apps).togglePinned("c", apps)
        assertTrue("c" !in l.pinned)
    }

    @Test fun pruningDropsUninstalledApps() {
        val l = Layout(hidden = setOf("a", "x"), pinned = setOf("b", "y"), order = listOf("a", "z", "b")).pruned(setOf("a", "b"))
        assertEquals(setOf("a"), l.hidden)
        assertEquals(setOf("b"), l.pinned)
        assertEquals(listOf("a", "b"), l.order)
    }
}
