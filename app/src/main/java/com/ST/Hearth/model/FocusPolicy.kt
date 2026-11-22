package com.ST.Hearth.model

/**
 * A focusable slot. TOP/GRID index into the top row / grid; RAIL indexes the inputs column (left); LIVE the
 * Live TV column (right); GEAR is the single settings icon (index 0).
 */
data class Slot(val section: Section, val index: Int)

enum class Direction { LEFT, RIGHT, UP, DOWN }

/**
 * D-pad focus rules for the home screen. Rows never wrap. Left from the first column enters the inputs column and
 * Right from the end of a row enters the Live TV column (when they exist); the opposite direction returns to where
 * you were. Up from the top row reaches the settings icon.
 * Up/Down between the top row and the grid keep the nearest column.
 */
class FocusPolicy(
    private val topCount: Int,
    private val gridCount: Int,
    private val railCount: Int = 0,
    private val columns: Int = 5,
    private val liveCount: Int = 0,
) {

    init {
        require(topCount in 0..columns) { "top row holds at most $columns" }
        require(gridCount >= 0 && railCount >= 0 && liveCount >= 0)
    }

    private val gear = Slot(Section.GEAR, 0)

    fun first(): Slot = when {
        topCount > 0 -> Slot(Section.TOP, 0)
        gridCount > 0 -> Slot(Section.GRID, 0)
        else -> gear
    }

    /** Clamps a remembered slot to the current sizes, or falls back to [first]. */
    fun clamp(slot: Slot?): Slot = when {
        slot == null -> first()
        slot.section == Section.TOP && topCount > 0 -> Slot(Section.TOP, slot.index.coerceIn(0, topCount - 1))
        slot.section == Section.GRID && gridCount > 0 -> Slot(Section.GRID, slot.index.coerceIn(0, gridCount - 1))
        slot.section == Section.RAIL && railCount > 0 -> Slot(Section.RAIL, slot.index.coerceIn(0, railCount - 1))
        slot.section == Section.LIVE && liveCount > 0 -> Slot(Section.LIVE, slot.index.coerceIn(0, liveCount - 1))
        slot.section == Section.GEAR -> gear
        else -> first()
    }

    /**
     * Where focus goes from [from] for [dir]; returns [from] itself when the move is blocked.
     * [lastContent] is the tile focused before entering the rail or gear; [lastRail] the rail entry used last.
     */
    fun next(from: Slot, dir: Direction, lastContent: Slot? = null, lastRail: Int = 0, lastLive: Int = 0): Slot = when (from.section) {
        Section.TOP -> fromTop(from, dir, lastRail, lastLive)
        Section.GRID -> fromGrid(from, dir, lastRail, lastLive)
        Section.RAIL -> fromRail(from.index, dir, lastContent)
        Section.LIVE -> fromLive(from.index, dir, lastContent)
        Section.GEAR -> fromGear(dir, lastContent)
    }

    private fun live(from: Slot, lastLive: Int): Slot =
        if (liveCount > 0) Slot(Section.LIVE, lastLive.coerceIn(0, liveCount - 1)) else from

    private fun fromLive(i: Int, dir: Direction, lastContent: Slot?): Slot = when (dir) {
        Direction.UP -> Slot(Section.LIVE, (i - 1).coerceAtLeast(0))
        Direction.DOWN -> Slot(Section.LIVE, (i + 1).coerceAtMost(liveCount - 1))
        Direction.LEFT -> content(lastContent)
        Direction.RIGHT -> Slot(Section.LIVE, i)
    }

    private fun content(last: Slot?): Slot =
        if (last != null && (last.section == Section.TOP || last.section == Section.GRID)) clamp(last) else first()

    private fun rail(from: Slot, lastRail: Int): Slot =
        if (railCount > 0) Slot(Section.RAIL, lastRail.coerceIn(0, railCount - 1)) else from

    private fun fromRail(i: Int, dir: Direction, lastContent: Slot?): Slot = when (dir) {
        Direction.UP -> Slot(Section.RAIL, (i - 1).coerceAtLeast(0))
        Direction.DOWN -> Slot(Section.RAIL, (i + 1).coerceAtMost(railCount - 1))
        Direction.RIGHT -> content(lastContent)
        Direction.LEFT -> Slot(Section.RAIL, i)
    }

    private fun fromGear(dir: Direction, lastContent: Slot?): Slot {
        if (dir != Direction.DOWN) return gear
        return when {
            topCount > 0 -> if (lastContent?.section == Section.TOP) clamp(lastContent) else Slot(Section.TOP, 0)
            gridCount > 0 -> Slot(Section.GRID, 0)
            else -> gear
        }
    }

    private fun fromTop(from: Slot, dir: Direction, lastRail: Int, lastLive: Int): Slot {
        val i = from.index
        return when (dir) {
            Direction.LEFT -> if (i == 0) rail(from, lastRail) else Slot(Section.TOP, i - 1)
            Direction.RIGHT -> if (i == topCount - 1) live(from, lastLive) else Slot(Section.TOP, i + 1)
            Direction.UP -> gear
            Direction.DOWN -> if (gridCount > 0) Slot(Section.GRID, i.coerceAtMost(minOf(columns, gridCount) - 1)) else from
        }
    }

    private fun fromGrid(from: Slot, dir: Direction, lastRail: Int, lastLive: Int): Slot {
        val j = from.index
        val row = j / columns
        val col = j % columns
        val lastRow = (gridCount - 1) / columns
        return when (dir) {
            Direction.LEFT -> if (col == 0) rail(from, lastRail) else Slot(Section.GRID, j - 1)
            Direction.RIGHT -> if (col == columns - 1 || j == gridCount - 1) live(from, lastLive) else Slot(Section.GRID, j + 1)
            Direction.UP -> when {
                row > 0 -> Slot(Section.GRID, j - columns)
                topCount > 0 -> Slot(Section.TOP, col.coerceAtMost(topCount - 1))
                else -> gear
            }
            Direction.DOWN -> if (row == lastRow) from else Slot(Section.GRID, (j + columns).coerceAtMost(gridCount - 1))
        }
    }
}
