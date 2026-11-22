package com.ST.Hearth.model

/**
 * Move mode: one step per press. Remotes deliver repeats even for a slightly long press (Android starts them
 * about 400 ms in), so repeats only count once the key has really been held, and then at a steady pace.
 */
object MovePacing {
    const val HOLD_MS = 650L
    const val STEP_MS = 350L

    fun shouldStep(repeatCount: Int, heldMs: Long, sinceLastStepMs: Long): Boolean =
        repeatCount == 0 || (heldMs >= HOLD_MS && sinceLastStepMs >= STEP_MS)
}
