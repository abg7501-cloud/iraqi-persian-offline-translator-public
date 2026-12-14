package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NllbDecoderOutputTest {
    @Test
    fun selectsLastPositionFromInitialTwoTokenDecoderInput() {
        assertEquals(256053L, NllbDecoderOutput.selectNextToken(longArrayOf(2L, 256053L)))
    }

    @Test
    fun selectsFinalTokenWhenDecoderReturnsSeveralPositions() {
        assertEquals(910L, NllbDecoderOutput.selectNextToken(longArrayOf(2L, 256053L, 910L)))
    }

    @Test
    fun selectsSinglePositionAfterCacheIsEnabled() {
        assertEquals(42L, NllbDecoderOutput.selectNextToken(longArrayOf(42L)))
    }

    @Test
    fun rejectsEmptyDecoderOutput() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbDecoderOutput.selectNextToken(longArrayOf())
        }
    }
}
