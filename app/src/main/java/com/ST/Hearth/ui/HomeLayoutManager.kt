package com.ST.Hearth.ui

import android.content.Context
import android.graphics.Rect
import android.view.View
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView

/**
 * Grid with TV-style scrolling: while focus is in the top row the page sits at the very top (shelf fully
 * visible); in the grid the focused row is kept a little below the middle of the screen.
 */
class HomeLayoutManager(
    context: Context,
    columns: Int,
    private val adapter: HomeAdapter,
    private val isTopRow: (Int) -> Boolean,
    private val shelfHeight: Int,
    private val onLayoutDone: () -> Unit,
) : GridLayoutManager(context, columns) {

    override fun onLayoutCompleted(state: RecyclerView.State?) {
        super.onLayoutCompleted(state)
        onLayoutDone()
    }

    init {
        spanSizeLookup = object : SpanSizeLookup() {
            override fun getSpanSize(position: Int) = if (adapter.isFullWidth(position)) columns else 1
        }
        isItemPrefetchEnabled = true
    }

    override fun requestChildRectangleOnScreen(
        parent: RecyclerView,
        child: View,
        rect: Rect,
        immediate: Boolean,
        focusedChildVisible: Boolean,
    ): Boolean {
        val dy = scrollNeeded(child)
        if (dy == 0) return false
        if (immediate) parent.scrollBy(0, dy) else parent.smoothScrollBy(0, dy, Motion.EASE, Motion.SCROLL_MS)
        return true
    }

    fun scrollNeeded(child: View): Int {
        val pos = getPosition(child)
        return if (isTopRow(pos)) {
            val shelf = findViewByPosition(0)
            if (shelf != null) getDecoratedTop(shelf) - paddingTop else getDecoratedTop(child) - (paddingTop + shelfHeight)
        } else {
            val center = (getDecoratedTop(child) + getDecoratedBottom(child)) / 2
            center - (height * 0.56f).toInt()
        }
    }
}
