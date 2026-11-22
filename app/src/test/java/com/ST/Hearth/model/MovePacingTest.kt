package com.ST.Hearth.model

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MovePacingTest {

    @Test
    fun everyPressSteps() = assertTrue(MovePacing.shouldStep(0, 0, 0))

    @Test
    fun repeatsFromAShortPressAreIgnored() {
        // key-down then repeats within the first ~600 ms (a normal or slightly long press)
        assertFalse(MovePacing.shouldStep(1, 80, 80))
        assertFalse(MovePacing.shouldStep(1, 420, 420))
        assertFalse(MovePacing.shouldStep(5, 600, 600))
    }

    @Test
    fun aRealHoldStepsAtASteadyPace() {
        assertTrue(MovePacing.shouldStep(9, 700, 700))
        assertFalse(MovePacing.shouldStep(10, 750, 50))
        assertTrue(MovePacing.shouldStep(16, 1050, 350))
    }
}
