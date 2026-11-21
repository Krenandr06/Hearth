package com.ST.Hearth.model

import com.ST.Hearth.model.Direction.DOWN
import com.ST.Hearth.model.Direction.LEFT
import com.ST.Hearth.model.Direction.RIGHT
import com.ST.Hearth.model.Direction.UP
import com.ST.Hearth.model.Section.GEAR
import com.ST.Hearth.model.Section.GRID
import com.ST.Hearth.model.Section.RAIL
import com.ST.Hearth.model.Section.TOP
import org.junit.Assert.assertEquals
import org.junit.Test

class FocusPolicyTest {

    // 5 top-row apps; 12 grid apps -> grid rows: 0..4, 5..9, 10..11; 3 HDMI inputs in the rail
    private val p = FocusPolicy(topCount = 5, gridCount = 12, railCount = 3)
    private val noRail = FocusPolicy(topCount = 5, gridCount = 12, railCount = 0)
    private val gear = Slot(GEAR, 0)

    @Test
    fun firstFocusIsFirstTopRowAppThenGridThenGear() {
        assertEquals(Slot(TOP, 0), p.first())
        assertEquals(Slot(GRID, 0), FocusPolicy(0, 3).first())
        assertEquals(gear, FocusPolicy(0, 0, 2).first())
    }

    @Test
    fun noWrapAtRowEnds() {
        assertEquals(Slot(TOP, 4), p.next(Slot(TOP, 4), RIGHT))
        assertEquals(Slot(GRID, 4), p.next(Slot(GRID, 4), RIGHT))
        assertEquals(Slot(GRID, 11), p.next(Slot(GRID, 11), RIGHT))
    }

    @Test
    fun leftEdgeIsReservedWithoutInputs() {
        assertEquals(Slot(TOP, 0), noRail.next(Slot(TOP, 0), LEFT))
        assertEquals(Slot(GRID, 5), noRail.next(Slot(GRID, 5), LEFT))
        assertEquals(Slot(GRID, 6), noRail.next(Slot(GRID, 7), LEFT))
    }

    @Test
    fun leftFromFirstColumnEntersRailAtLastUsedEntry() {
        assertEquals(Slot(RAIL, 0), p.next(Slot(TOP, 0), LEFT))
        assertEquals(Slot(RAIL, 2), p.next(Slot(GRID, 5), LEFT, lastRail = 2))
        assertEquals(Slot(RAIL, 2), p.next(Slot(GRID, 5), LEFT, lastRail = 9))
    }

    @Test
    fun rightFromRailReturnsToTheSameTile() {
        assertEquals(Slot(GRID, 5), p.next(Slot(RAIL, 1), RIGHT, lastContent = Slot(GRID, 5)))
        assertEquals(Slot(TOP, 0), p.next(Slot(RAIL, 1), RIGHT, lastContent = null))
    }

    @Test
    fun railMovesUpAndDownWithoutWrapping() {
        assertEquals(Slot(RAIL, 1), p.next(Slot(RAIL, 0), DOWN))
        assertEquals(Slot(RAIL, 2), p.next(Slot(RAIL, 2), DOWN))
        assertEquals(Slot(RAIL, 0), p.next(Slot(RAIL, 0), UP))
        assertEquals(Slot(RAIL, 1), p.next(Slot(RAIL, 1), LEFT))
    }

    @Test
    fun upFromTopRowReachesGearAndDownComesBack() {
        assertEquals(gear, p.next(Slot(TOP, 3), UP))
        assertEquals(Slot(TOP, 3), p.next(gear, DOWN, lastContent = Slot(TOP, 3)))
        assertEquals(Slot(TOP, 0), p.next(gear, DOWN, lastContent = Slot(GRID, 7)))
        assertEquals(gear, p.next(gear, LEFT))
        assertEquals(gear, p.next(gear, RIGHT))
    }

    @Test
    fun gearIsReachableWhenEverythingIsHidden() {
        val empty = FocusPolicy(0, 0, 0)
        assertEquals(gear, empty.first())
        assertEquals(gear, empty.next(gear, DOWN))
        assertEquals(gear, FocusPolicy(0, 4).next(Slot(GRID, 2), UP))
    }

    @Test
    fun downFromTopRowKeepsColumn() {
        assertEquals(Slot(GRID, 2), p.next(Slot(TOP, 2), DOWN))
        assertEquals(Slot(GRID, 1), FocusPolicy(5, 2).next(Slot(TOP, 4), DOWN))
        assertEquals(Slot(TOP, 4), FocusPolicy(5, 0).next(Slot(TOP, 4), DOWN))
    }

    @Test
    fun upFromFirstGridRowGoesToNearestTopTile() {
        assertEquals(Slot(TOP, 3), p.next(Slot(GRID, 3), UP))
        assertEquals(Slot(TOP, 1), FocusPolicy(2, 8).next(Slot(GRID, 4), UP))
    }

    @Test
    fun upAndDownInsideGridMoveOneRow() {
        assertEquals(Slot(GRID, 8), p.next(Slot(GRID, 3), DOWN))
        assertEquals(Slot(GRID, 3), p.next(Slot(GRID, 8), UP))
        assertEquals(Slot(GRID, 11), p.next(Slot(GRID, 9), DOWN))
        assertEquals(Slot(GRID, 10), p.next(Slot(GRID, 10), DOWN))
    }

    @Test
    fun clampKeepsRememberedFocusValid() {
        assertEquals(Slot(GRID, 11), p.clamp(Slot(GRID, 40)))
        assertEquals(Slot(GRID, 0), FocusPolicy(0, 3).clamp(Slot(TOP, 2)))
        assertEquals(Slot(TOP, 0), p.clamp(null))
        assertEquals(Slot(RAIL, 2), p.clamp(Slot(RAIL, 7)))
        assertEquals(Slot(TOP, 0), noRail.clamp(Slot(RAIL, 1)))
        assertEquals(gear, p.clamp(gear))
    }
}
