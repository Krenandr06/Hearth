package com.ST.Hearth.ui

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.TextView
import com.ST.Hearth.R
import com.ST.Hearth.inputs.HdmiInput

/**
 * The inputs column: one labelled card per HDMI input ("Switch", with "Nintendo Switch" under it), with a filled
 * dot when something is connected and a hollow ring when not. The focused card turns white and lifts slightly.
 */
class InputRail(
    private val host: ViewGroup,
    private val onFocused: (Int) -> Unit,
) {
    private val list: ViewGroup = host.findViewById(R.id.railList)
    private var inputs: List<HdmiInput> = emptyList()

    val size get() = inputs.size

    fun input(index: Int): HdmiInput? = inputs.getOrNull(index)

    fun focusedView(): View? = (0 until list.childCount).map { list.getChildAt(it) }.firstOrNull { it.isFocused }

    fun focusedIndex(): Int = (0 until list.childCount).firstOrNull { list.getChildAt(it).isFocused } ?: -1

    fun focus(index: Int) {
        list.getChildAt(index.coerceIn(0, (list.childCount - 1).coerceAtLeast(0)))?.requestFocus()
    }

    fun submit(newInputs: List<HdmiInput>) {
        val keepFocus = focusedIndex()
        val sameIds = newInputs.map { it.id } == inputs.map { it.id }
        inputs = newInputs
        host.visibility = if (inputs.isEmpty()) View.GONE else View.VISIBLE
        if (!sameIds) {
            list.removeAllViews()
            val inflater = LayoutInflater.from(host.context)
            inputs.forEachIndexed { i, _ ->
                val v = inflater.inflate(R.layout.item_input, list, false)
                v.setOnFocusChangeListener { card, has ->
                    val s = if (has) FOCUS_SCALE else 1f
                    card.animate().scaleX(s).scaleY(s).setDuration(Motion.CARD_MS).setInterpolator(Motion.EASE).start()
                    if (has) onFocused(i)
                }
                list.addView(v)
            }
        }
        inputs.forEachIndexed { i, input -> bind(list.getChildAt(i), input) }
        if (keepFocus >= 0 && keepFocus < list.childCount && !list.hasFocus()) focus(keepFocus)
    }

    private fun bind(v: View, input: HdmiInput) {
        v.findViewById<TextView>(R.id.name).text = input.name
        val device = v.findViewById<TextView>(R.id.device)
        device.text = input.device.orEmpty()
        device.visibility = if (input.device == null) View.GONE else View.VISIBLE
        v.findViewById<View>(R.id.dot).setBackgroundResource(if (input.connected) R.drawable.dot_on else R.drawable.dot_off)
        val state = if (input.connected) ", " + host.context.getString(R.string.input_connected) else ""
        v.contentDescription = input.name + (input.device?.let { ", $it" } ?: "") + state
    }

    companion object {
        const val FOCUS_SCALE = 1.06f
    }
}
