package com.ST.Hearth.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.ST.Hearth.R

/** One card in a side column: a title, an optional line under it, and an optional connected dot. */
data class CardItem(val key: String, val title: String, val subtitle: String?, val dot: Boolean? = null, val description: String? = null)

/**
 * A column of frosted "haze" cards beside the apps: HDMI inputs on the left, Live TV on the right ([mirror]).
 * Cards rest angled in perspective like Stage Manager windows: pivoting on the outer edge, the inner edge (toward
 * the apps) pushed back. The focused card swings flat, lifts and brightens.
 */
class SideColumn(
    private val host: ViewGroup,
    listId: Int,
    private val mirror: Boolean,
    private val onFocused: (Int) -> Unit,
) {
    private val list: ViewGroup = host.findViewById(listId)
    private var items: List<CardItem> = emptyList()
    private val density = host.resources.displayMetrics.density

    val size get() = items.size

    fun focusedIndex(): Int = (0 until list.childCount).firstOrNull { list.getChildAt(it).isFocused } ?: -1

    fun focusedView(): View? = (0 until list.childCount).map { list.getChildAt(it) }.firstOrNull { it.isFocused }

    fun focus(index: Int) {
        list.getChildAt(index.coerceIn(0, (list.childCount - 1).coerceAtLeast(0)))?.requestFocus()
    }

    fun setFocusable(focusable: Boolean) {
        host.descendantFocusability = if (focusable) ViewGroup.FOCUS_AFTER_DESCENDANTS else ViewGroup.FOCUS_BLOCK_DESCENDANTS
    }

    fun submit(newItems: List<CardItem>) {
        val keepFocus = focusedIndex()
        val sameKeys = newItems.map { it.key } == items.map { it.key }
        items = newItems
        host.visibility = if (items.isEmpty()) View.GONE else View.VISIBLE
        if (!sameKeys) {
            list.removeAllViews()
            val inflater = LayoutInflater.from(host.context)
            items.forEachIndexed { i, _ ->
                val v = inflater.inflate(R.layout.item_side_card, list, false)
                v.cameraDistance = 2400 * density // close camera: real depth, like Stage Manager
                rest(v, animate = false)
                v.setOnFocusChangeListener { card, has ->
                    if (has) lift(card) else rest(card, animate = true)
                    if (has) onFocused(i)
                }
                list.addView(v)
            }
        }
        items.forEachIndexed { i, item -> bind(list.getChildAt(i), item) }
        if (keepFocus >= 0 && keepFocus < list.childCount && !list.hasFocus()) focus(keepFocus)
    }

    /** Resting: angled toward the apps (left column faces right, right column faces left). */
    private fun rest(v: View, animate: Boolean) {
        v.post { v.pivotX = if (mirror) v.width.toFloat() else 0f; v.pivotY = v.height / 2f }
        val angle = if (mirror) -REST_ANGLE else REST_ANGLE
        if (animate) {
            v.animate().rotationY(angle).scaleX(1f).scaleY(1f).alpha(REST_ALPHA).translationZ(0f)
                .setDuration(Motion.CARD_MS).setInterpolator(Motion.EASE).start()
        } else {
            v.rotationY = angle
            v.alpha = REST_ALPHA
        }
    }

    /** Focused: swings flat, lifts a little and brightens. */
    private fun lift(v: View) {
        v.animate().rotationY(0f).scaleX(FOCUS_SCALE).scaleY(FOCUS_SCALE).alpha(1f).translationZ(8 * density)
            .setDuration(Motion.CARD_MS + 60).setInterpolator(Motion.EASE).start()
    }

    private fun bind(v: View, item: CardItem) {
        v.findViewById<TextView>(R.id.name).text = item.title
        val sub = v.findViewById<TextView>(R.id.device)
        sub.text = item.subtitle.orEmpty()
        sub.visibility = if (item.subtitle == null) View.GONE else View.VISIBLE
        val dot = v.findViewById<View>(R.id.dot)
        dot.visibility = if (item.dot == null) View.GONE else View.VISIBLE
        if (item.dot != null) dot.setBackgroundResource(if (item.dot) R.drawable.dot_on else R.drawable.dot_off)
        v.contentDescription = item.description ?: listOfNotNull(item.title, item.subtitle).joinToString(", ")
    }

    companion object {
        const val FOCUS_SCALE = 1.06f
        /** Resting tilt about the outer edge, so the inner edge (toward the apps) recedes. */
        const val REST_ANGLE = 42f
        const val REST_ALPHA = 0.82f
    }
}
