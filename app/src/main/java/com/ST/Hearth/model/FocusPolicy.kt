package com.ST.Hearth.model

/** A focusable slot: index inside the top row, or inside the grid (where the Settings tile is the last slot). */
data class Slot(val section: Section, val index: Int)

enum class Direction { LEFT, RIGHT, UP, DOWN }

/**
 * D-pad focus rules for the home screen. Rows never wrap, the left edge is reserved (Left on the first
 * column stays put), and Up/Down between the top row and the grid keep the nearest column.
 */
class FocusPolicy(private val topCount: Int, private val gridCount: Int, private val columns: Int = 5) {

    init {
        require(topCount in 0..columns) { "top row holds at most $columns" }
        require(gridCount >= 1) { "grid always holds the Settings tile" }
    }

    fun first(): Slot = if (topCount > 0) Slot(Section.TOP, 0) else Slot(Section.GRID, 0)

    /** Clamps a remembered slot to the current sizes, or falls back to [first]. */
    fun clamp(slot: Slot?): Slot = when {
        slot == null -> first()
        slot.section == Section.TOP && topCount > 0 -> Slot(Section.TOP, slot.index.coerceIn(0, topCount - 1))
        slot.section == Section.GRID -> Slot(Section.GRID, slot.index.coerceIn(0, gridCount - 1))
        else -> first()
    }

    /** Where focus goes from [from] for [dir]; returns [from] itself when the move is blocked. */
    fun next(from: Slot, dir: Direction): Slot = when (from.section) {
        Section.TOP -> fromTop(from.index, dir)
        Section.GRID -> fromGrid(from.index, dir)
    }

    private fun fromTop(i: Int, dir: Direction): Slot = when (dir) {
        Direction.LEFT -> Slot(Section.TOP, (i - 1).coerceAtLeast(0))
        Direction.RIGHT -> Slot(Section.TOP, (i + 1).coerceAtMost(topCount - 1))
        Direction.UP -> Slot(Section.TOP, i)
        Direction.DOWN -> Slot(Section.GRID, i.coerceAtMost(minOf(columns, gridCount) - 1))
    }

    private fun fromGrid(j: Int, dir: Direction): Slot {
        val row = j / columns
        val col = j % columns
        val lastRow = (gridCount - 1) / columns
        val target = when (dir) {
            Direction.LEFT -> if (col == 0) j else j - 1
            Direction.RIGHT -> if (col == columns - 1 || j == gridCount - 1) j else j + 1
            Direction.UP -> if (row == 0) {
                return if (topCount > 0) Slot(Section.TOP, col.coerceAtMost(topCount - 1)) else Slot(Section.GRID, j)
            } else {
                j - columns
            }
            Direction.DOWN -> when {
                row == lastRow -> j
                else -> (j + columns).coerceAtMost(gridCount - 1)
            }
        }
        return Slot(Section.GRID, target)
    }
}
