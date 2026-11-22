package com.ST.Hearth.ui

import android.view.animation.PathInterpolator

/** Shared motion: one smooth ease-out curve and the durations used across the home screen. */
object Motion {
    /** Gentle ease-out: quick to respond, long soft landing. */
    val EASE = PathInterpolator(0.25f, 0.1f, 0.25f, 1f)
    const val SCROLL_MS = 420
    const val BACKDROP_MS = 350L
    const val CARD_MS = 250L
    const val MENU_MS = 200L
}
