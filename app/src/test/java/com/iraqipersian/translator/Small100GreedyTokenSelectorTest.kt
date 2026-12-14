package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Small100GreedyTokenSelectorTest {
    @Test
    fun selectsMaximumFromFinalSequencePositionOnly() {
        val logits = floatArrayOf(
            100f, 90f, 80f,
            -3f, 2f, 1f
        )
        assertEquals(2, Small100GreedyTokenSelector.selectLastToken(logits, 2, 3))
    }

    @Test
    fun choosesLowestTokenIdWhenScoresTie() {
        assertEquals(0, Small100GreedyTokenSelector.selectLastToken(floatArrayOf(4f, 4f, 2f), 1, 3))
    }

    @Test
    fun skipsForbiddenAndNonFiniteScores() {
        val logits = floatArrayOf(Float.NaN, 9f, Float.POSITIVE_INFINITY, 8f)
        assertEquals(3, Small100GreedyTokenSelector.selectLastToken(logits, 1, 4, setOf(1)))
    }

    @Test
    fun alwaysSuppressesPinnedPadTokenEvenWhenItHasTheHighestScore() {
        assertEquals(
            2,
            Small100GreedyTokenSelector.selectLastToken(floatArrayOf(1f, 100f, 2f), 1, 3)
        )
    }

    @Test
    fun rejectsMismatchedTensorDimensions() {
        assertThrows(IllegalArgumentException::class.java) {
            Small100GreedyTokenSelector.selectLastToken(floatArrayOf(1f, 2f), 1, 3)
        }
    }

    @Test
    fun rejectsInvalidForbiddenTokenId() {
        assertThrows(IllegalArgumentException::class.java) {
            Small100GreedyTokenSelector.selectLastToken(floatArrayOf(1f, 2f), 1, 2, setOf(2))
        }
    }

    @Test
    fun rejectsWhenNoFiniteTokenCanBeSelected() {
        assertThrows(IllegalArgumentException::class.java) {
            Small100GreedyTokenSelector.selectLastToken(
                floatArrayOf(Float.NaN, Float.NEGATIVE_INFINITY), 1, 2
            )
        }
    }
}
