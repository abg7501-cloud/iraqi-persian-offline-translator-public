package com.iraqipersian.translator

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.assertThrows
import org.junit.Test

class NllbGenerationStopPolicyTest {
    @Test
    fun stopsWhenDecoderProducesEosBeforeBudget() {
        assertTrue(
            NllbGenerationStopPolicy.shouldStop(
                nextTokenId = NllbSequenceFraming.EOS_TOKEN_ID,
                generatedTokenCount = 1,
                maxNewTokens = 64
            )
        )
    }

    @Test
    fun continuesForOrdinaryTokenBelowBudget() {
        assertFalse(
            NllbGenerationStopPolicy.shouldStop(
                nextTokenId = 42L,
                generatedTokenCount = 1,
                maxNewTokens = 64
            )
        )
    }

    @Test
    fun stopsWhenTokenBudgetIsReached() {
        assertTrue(
            NllbGenerationStopPolicy.shouldStop(
                nextTokenId = 42L,
                generatedTokenCount = 64,
                maxNewTokens = 64
            )
        )
    }

    @Test
    fun stopsAtBudgetEvenWhenLastTokenIsNotEos() {
        assertTrue(
            NllbGenerationStopPolicy.shouldStop(
                nextTokenId = 42L,
                generatedTokenCount = 3,
                maxNewTokens = 3
            )
        )
    }

    @Test
    fun rejectsInvalidCountsBudgetsAndTokenIds() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbGenerationStopPolicy.shouldStop(42L, 0, 10)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbGenerationStopPolicy.shouldStop(42L, 1, 0)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbGenerationStopPolicy.shouldStop(-1L, 1, 10)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbGenerationStopPolicy.shouldStop(42L, 1, 10, eosTokenId = 256206L)
        }
    }
}
