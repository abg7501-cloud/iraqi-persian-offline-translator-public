package com.iraqipersian.translator

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class Small100SequenceFramingTest {
    @Test
    fun iraqiToPersianPrependsPersianTargetToken() {
        val framed = Small100SequenceFraming.frameEncoderInput(
            longArrayOf(42L, Small100SequenceFraming.EOS_TOKEN_ID),
            iraqiToPersian = true
        )

        assertArrayEquals(longArrayOf(128025L, 42L, 2L), framed)
    }

    @Test
    fun persianToIraqiPrependsArabicTargetToken() {
        val framed = Small100SequenceFraming.frameEncoderInput(
            longArrayOf(84L, 2L),
            iraqiToPersian = false
        )

        assertArrayEquals(longArrayOf(128006L, 84L, 2L), framed)
    }

    @Test
    fun targetLanguageCodesMatchPinnedLanguageMap() {
        assertEquals("fa", Small100SequenceFraming.targetLanguageCode(true))
        assertEquals("ar", Small100SequenceFraming.targetLanguageCode(false))
    }

    @Test
    fun rejectsTokenizerOutputWithoutEos() {
        assertThrows(IllegalArgumentException::class.java) {
            Small100SequenceFraming.frameEncoderInput(longArrayOf(42L), true)
        }
    }

    @Test
    fun rejectsTokenIdsOutsidePinnedVocabulary() {
        assertThrows(IllegalArgumentException::class.java) {
            Small100SequenceFraming.frameEncoderInput(longArrayOf(128112L, 2L), true)
        }
    }

    @Test
    fun rejectsInputThatExceedsConfiguredMaximum() {
        assertThrows(IllegalArgumentException::class.java) {
            Small100SequenceFraming.frameEncoderInput(
                longArrayOf(10L, 11L, 2L),
                iraqiToPersian = true,
                maxSequenceLength = 3
            )
        }
    }
}
