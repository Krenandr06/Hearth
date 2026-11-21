package com.ST.Hearth.model

import com.ST.Hearth.model.Direction.DOWN
import com.ST.Hearth.model.Direction.LEFT
import com.ST.Hearth.model.Direction.RIGHT
import com.ST.Hearth.model.Direction.UP
import com.ST.Hearth.model.Section.GRID
import com.ST.Hearth.model.Section.TOP
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusPolicyTest {

    // 5 top-row apps; 12 grid slots (11 apps + Settings) -> grid rows: 0..4, 5..9, 10..11
    private val p = FocusPolicy(topCount = 5, gridCount = 12)

    @Test
    fun firstFocusIsFirstTopRowApp() {
        assertEquals(Slot(TOP, 0), p.first())
        assertEquals(Slot(GRID, 0), FocusPolicy(0, 3).first())
    }

    @Test
    fun noWrapAtRowEnds() {
        assertEquals(Slot(TOP, 4), p.next(Slot(TOP, 4), RIGHT))
        assertEquals(Slot(GRID, 4), p.next(Slot(GRID, 4), RIGHT))
        assertEquals(Slot(GRID, 11), p.next(Slot(GRID, 11), RIGHT))
    }

    @Test
    fun leftEdgeIsReserved() {
        assertEquals(Slot(TOP, 0), p.next(Slot(TOP, 0), LEFT))
        assertEquals(Slot(GRID, 5), p.next(Slot(GRID, 5), LEFT))
        assertEquals(Slot(GRID, 6), p.next(Slot(GRID, 7), LEFT))
    }

    @Test
    fun downFromTopRowKeepsColumn() {
        assertEquals(Slot(GRID, 2), p.next(Slot(TOP, 2), DOWN))
        // grid shorter than the column: nearest is its last slot
        assertEquals(Slot(GRID, 1), FocusPolicy(5, 2).next(Slot(TOP, 4), DOWN))
    }

    @Test
    fun upFromFirstGridRowGoesToNearestTopTile() {
        assertEquals(Slot(TOP, 3), p.next(Slot(GRID, 3), UP))
        assertEquals(Slot(TOP, 1), FocusPolicy(2, 8).next(Slot(GRID, 4), UP))
        assertEquals(Slot(GRID, 2), FocusPolicy(0, 8).next(Slot(GRID, 2), UP))
        assertEquals(Slot(TOP, 0), p.next(Slot(TOP, 0), UP))
    }

    @Test
    fun upAndDownInsideGridMoveOneRow() {
        assertEquals(Slot(GRID, 8), p.next(Slot(GRID, 3), DOWN))
        assertEquals(Slot(GRID, 3), p.next(Slot(GRID, 8), UP))
        // into a short last row: clamp to its last slot (Settings)
        assertEquals(Slot(GRID, 11), p.next(Slot(GRID, 9), DOWN))
        // last row: Down is blocked
        assertEquals(Slot(GRID, 10), p.next(Slot(GRID, 10), DOWN))
    }

    @Test
    fun clampKeepsRememberedFocusValid() {
        assertEquals(Slot(GRID, 11), p.clamp(Slot(GRID, 40)))
        assertEquals(Slot(GRID, 0), FocusPolicy(0, 3).clamp(Slot(TOP, 2)))
        assertEquals(Slot(TOP, 0), p.clamp(null))
    }
}
