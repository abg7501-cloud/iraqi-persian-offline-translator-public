package com.iraqipersian.translator

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class NllbEncoderInputTest {
    @Test
    fun directionSafeBuilderFramesIraqiSourceCorrectly() {
        val result = NllbEncoderInputBuilder.buildSourceForDirection(
            contentTokenIds = listOf(17L, 23L),
            iraqiToPersian = true,
            maxSequenceLength = 5
        )
        assertArrayEquals(longArrayOf(256003L, 17L, 23L, 2L, 1L), result.inputIds)
        assertArrayEquals(longArrayOf(1L, 1L, 1L, 1L, 0L), result.attentionMask)
    }

    @Test
    fun directionSafeBuilderFramesPersianSourceCorrectly() {
        val result = NllbEncoderInputBuilder.buildSourceForDirection(
            contentTokenIds = listOf(31L),
            iraqiToPersian = false,
            maxSequenceLength = 4
        )
        assertArrayEquals(longArrayOf(256053L, 31L, 2L, 1L), result.inputIds)
        assertArrayEquals(longArrayOf(1L, 1L, 1L, 0L), result.attentionMask)
    }

    @Test
    fun directionSafeBuilderRejectsFramedSequenceOverPinnedLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbEncoderInputBuilder.buildSourceForDirection(
                contentTokenIds = List(1023) { 5L },
                iraqiToPersian = true
            )
        }
    }

    @Test
    fun padsInputOnRightAndBuildsAttentionMask() {
        val result = NllbEncoderInputBuilder.build(
            framedTokenIds = listOf(256003L, 17L, 2L),
            maxSequenceLength = 5
        )

        assertArrayEquals(longArrayOf(256003L, 17L, 2L, 1L, 1L), result.inputIds)
        assertArrayEquals(longArrayOf(1L, 1L, 1L, 0L, 0L), result.attentionMask)
    }

    @Test
    fun exactMaximumLengthDoesNotAddPadding() {
        val result = NllbEncoderInputBuilder.build(
            framedTokenIds = listOf(256053L, 9L, 2L),
            maxSequenceLength = 3
        )

        assertArrayEquals(longArrayOf(256053L, 9L, 2L), result.inputIds)
        assertArrayEquals(longArrayOf(1L, 1L, 1L), result.attentionMask)
    }

    @Test
    fun rejectsConfiguredMaximumAbovePinnedTokenizerLimit() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbEncoderInputBuilder.build(
                framedTokenIds = listOf(256003L, 2L),
                maxSequenceLength = NllbSequenceFraming.MAX_SEQUENCE_LENGTH + 1
            )
        }
    }

    @Test
    fun rejectsInputLongerThanMaximum() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbEncoderInputBuilder.build(listOf(256003L, 4L, 5L, 2L), 3)
        }
    }

    @Test
    fun rejectsTokenIdsOutsidePinnedVocabulary() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbEncoderInputBuilder.build(listOf(NllbSequenceFraming.VOCABULARY_SIZE), 4)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbEncoderInputBuilder.build(listOf(256003L, 2L), 4, padTokenId = 256206L)
        }
    }

    @Test
    fun rejectsEmptyOrNegativeInputAndInvalidLimits() {
        assertThrows(IllegalArgumentException::class.java) {
            NllbEncoderInputBuilder.build(emptyList(), 4)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbEncoderInputBuilder.build(listOf(256003L, -1L, 2L), 4)
        }
        assertThrows(IllegalArgumentException::class.java) {
            NllbEncoderInputBuilder.build(listOf(256003L, 2L), 0)
        }
    }
}
