package com.ST.Hearth.ui

import android.view.View
import androidx.dynamicanimation.animation.DynamicAnimation
import androidx.dynamicanimation.animation.SpringAnimation
import androidx.dynamicanimation.animation.SpringForce

/**
 * Select feedback with Apple-like organic springs: pressing in sinks the focused item (firm, no bounce);
 * releasing lets it spring back with a soft overshoot.
 */
object Press {
    private const val DEPTH = 0.93f

    /** Sinks [view] from its current scale; returns that scale so [release] can return to it. */
    fun pressIn(view: View): Float {
        val rest = (view.getTag(TAG_REST) as? Float) ?: view.scaleX
        view.setTag(TAG_REST, rest)
        spring(view, rest * DEPTH, stiffness = 900f, damping = 1f)
        return rest
    }

    /** Springs [view] back to where it was before [pressIn], with a soft overshoot. */
    fun release(view: View) {
        val rest = (view.getTag(TAG_REST) as? Float) ?: return
        view.setTag(TAG_REST, null)
        spring(view, rest, stiffness = 420f, damping = 0.55f)
    }

    private fun spring(view: View, target: Float, stiffness: Float, damping: Float) {
        for (property in listOf(DynamicAnimation.SCALE_X, DynamicAnimation.SCALE_Y)) {
            val key = if (property === DynamicAnimation.SCALE_X) TAG_X else TAG_Y
            val anim = (view.getTag(key) as? SpringAnimation) ?: SpringAnimation(view, property).also { view.setTag(key, it) }
            anim.spring = SpringForce(target).setStiffness(stiffness).setDampingRatio(damping)
            anim.start()
        }
    }

    // View tags (resource-free keys: any int with the 0x7f... app range would do; these are unique constants).
    private val TAG_REST = com.ST.Hearth.R.id.press_rest
    private val TAG_X = com.ST.Hearth.R.id.press_x
    private val TAG_Y = com.ST.Hearth.R.id.press_y
}
