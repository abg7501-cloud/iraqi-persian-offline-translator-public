package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class NllbSequenceFramingTest {
    @Test
    fun pinnedTokenizerUsesNewPrefixBehavior() {
        assertFalse(NllbSequenceFraming.LEGACY_BEHAVIOUR)
        assertEquals(
            "261c31d1a5732c67cdd16d80e8d6088507c7ccea",
            NllbSequenceFraming.TOKENIZER_SOURCE_REVISION
        )
    }

    @Test
    fun pinnedLanguageAndSpecialTokenIdsMatchNllbVocabulary() {
        assertEquals(256003L, NllbSequenceFraming.IRAQI_LANGUAGE_TOKEN_ID)
        assertEquals(256053L, NllbSequenceFraming.PERSIAN_LANGUAGE_TOKEN_ID)
        assertEquals(2L, NllbSequenceFraming.EOS_TOKEN_ID)
        assertEquals(1L, NllbSequenceFraming.PAD_TOKEN_ID)
    }

    @Test
    fun languageTokenRoutingIsCorrectInBothDirections() {
        assertEquals(256003L, NllbSequenceFraming.sourceLanguageTokenId(true))
        assertEquals(256053L, NllbSequenceFraming.targetLanguageTokenId(true))
        assertEquals(256053L, NllbSequenceFraming.sourceLanguageTokenId(false))
        assertEquals(256003L, NllbSequenceFraming.targetLanguageTokenId(false))
    }

    @Test
    fun decoderStartsWithRequestedTargetLanguageInBothDirections() {
        assertEquals(
            NllbSequenceFraming.PERSIAN_LANGUAGE_TOKEN_ID,
            NllbSequenceFraming.decoderStartTokenIdForDirection(iraqiToPersian = true)
        )
        assertEquals(
            NllbSequenceFraming.IRAQI_LANGUAGE_TOKEN_ID,
            NllbSequenceFraming.decoderStartTokenIdForDirection(iraqiToPersian = false)
        )
    }

    @Test
    fun sourceSequenceUsesPinnedIraqiTokenId() {
        assertEquals(
            listOf(256003L, 42L, 17L, 2L),
            NllbSequenceFraming.frameSource(
                listOf(42L, 17L),
                NllbSequenceFraming.IRAQI_LANGUAGE_TOKEN_ID,
                NllbSequenceFraming.EOS_TOKEN_ID
            )
        )
    }

    @Test
    fun targetSequenceUsesPinnedPersianTokenId() {
        assertEquals(
            listOf(256053L, 71L, 93L, 2L),
            NllbSequenceFraming.frameTargetReference(
                listOf(71L, 93L),
                NllbSequenceFraming.PERSIAN_LANGUAGE_TOKEN_ID,
                NllbSequenceFraming.EOS_TOKEN_ID
            )
        )
    }

    @Test
    fun directionSafeFramingUsesIraqiAndPersianTokensCorrectly() {
        assertEquals(
            listOf(256003L, 10L, 2L),
            NllbSequenceFraming.frameSourceForDirection(listOf(10L), iraqiToPersian = true)
        )
        assertEquals(
            listOf(256053L, 20L, 2L),
            NllbSequenceFraming.frameTargetReferenceForDirection(listOf(20L), iraqiToPersian = true)
        )
        assertEquals(
            listOf(256053L, 10L, 2L),
            NllbSequenceFraming.frameSourceForDirection(listOf(10L), iraqiToPersian = false)
        )
        assertEquals(
            listOf(256003L, 20L, 2L),
            NllbSequenceFraming.frameTargetReferenceForDirection(listOf(20L), iraqiToPersian = false)
        )
    }

    @Test
    fun sourceSequenceHasSourceLanguagePrefixAndEosSuffix() {
        assertEquals(
            listOf(256003L, 42L, 17L, 2L),
            NllbSequenceFraming.frameSource(listOf(42L, 17L), 256003L, 2L)
        )
    }

    @Test
    fun targetReferenceHasTargetLanguagePrefixAndEosSuffix() {
        assertEquals(
            listOf(256053L, 71L, 93L, 2L),
            NllbSequenceFraming.frameTargetReference(
                listOf(71L, 93L),
                NllbSequenceFraming.PERSIAN_LANGUAGE_TOKEN_ID,
                NllbSequenceFraming.EOS_TOKEN_ID
            )
        )
    }

    @Test
    fun emptyContentStillKeepsLanguageAndEosTokens() {
        assertEquals(
            listOf(256003L, 2L),
            NllbSequenceFraming.frameSource(emptyList(), 256003L, 2L)
        )
    }

    @Test
    fun rejectsTokenIdsOutsidePinnedVocabulary() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbSequenceFraming.frameSource(listOf(256206L), 256003L, 2L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbSequenceFraming.frameSource(emptyList(), 256206L, 2L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbSequenceFraming.frameSource(emptyList(), 256003L, 256206L)
        }
    }

    @Test
    fun enforcesPinnedTokenizerMaximumSequenceLength() {
        val atLimit = NllbSequenceFraming.frameSource(List(1022) { 17L }, 256003L, 2L)
        assertEquals(1024, atLimit.size)
        assertThrows(IllegalArgumentException::class.java) {
            NllbSequenceFraming.frameSource(List(1023) { 17L }, 256003L, 2L)
        }
    }

    @Test
    fun rejectsNegativeTokenIds() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbSequenceFraming.frameSource(listOf(-1L), 256003L, 2L)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbSequenceFraming.frameTargetReference(emptyList(), -1L, 2L)
        }
    }
}
