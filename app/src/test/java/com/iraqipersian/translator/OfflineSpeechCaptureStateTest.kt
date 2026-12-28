package com.iraqipersian.translator

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class OfflineSpeechCaptureStateTest {
    @Test
    fun keepsCaptureRequestActiveWhileModelLoadsWithoutClaimingRecording() {
        val state = OfflineSpeechCaptureState()

        assertTrue(state.requestStart())
        assertTrue(state.isCaptureRequested())
        assertFalse(state.isRecording())
        assertTrue(state.markRecordingStarted())
        assertTrue(state.isRecording())
    }

    @Test
    fun cancellationBeforeAudioRecordStartsPreventsRecording() {
        val state = OfflineSpeechCaptureState()

        assertTrue(state.requestStart())
        state.cancel()

        assertFalse(state.isCaptureRequested())
        assertFalse(state.markRecordingStarted())
        assertFalse(state.isRecording())
    }

    @Test
    fun rejectsDuplicateCaptureRequestsUntilPreviousRequestFinishes() {
        val state = OfflineSpeechCaptureState()

        assertTrue(state.requestStart())
        assertFalse(state.requestStart())
        state.cancel()
        assertTrue(state.requestStart())
    }

    @Test
    fun cancellationStopsAnActiveRecording() {
        val state = OfflineSpeechCaptureState()

        assertTrue(state.requestStart())
        assertTrue(state.markRecordingStarted())
        state.cancel()

        assertFalse(state.isCaptureRequested())
        assertFalse(state.isRecording())
    }
}

    @Test
    fun partialTranscriptOnlyGrowsAndDoesNotReplaceEarlierWords() {
        assertTrue(WhisperPartialTranscriptPolicy.shouldReplace("", "سلام حال"))
        assertTrue(WhisperPartialTranscriptPolicy.shouldReplace("سلام حال", "سلام حال شما"))
        assertFalse(WhisperPartialTranscriptPolicy.shouldReplace("سلام حال شما", "سلام حال"))
        assertFalse(WhisperPartialTranscriptPolicy.shouldReplace("سلام حال", "سلام خانم"))
        assertFalse(WhisperPartialTranscriptPolicy.shouldReplace("سلام حال", "سلام حال؟"))
    }
