package com.iraqipersian.translator

import java.text.Normalizer
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Separates a user's request to capture audio from the actual microphone-recording state.
 * A request remains active while the bundled model is loading; recording becomes active
 * only after AudioRecord has successfully started.
 */
internal class OfflineSpeechCaptureState {
    private val captureRequested = AtomicBoolean(false)
    private val recording = AtomicBoolean(false)

    fun requestStart(): Boolean {
        if (!captureRequested.compareAndSet(false, true)) return false
        recording.set(false)
        return true
    }

    fun isCaptureRequested(): Boolean = captureRequested.get()

    fun markRecordingStarted(): Boolean {
        if (!captureRequested.get()) return false
        recording.set(true)
        if (!captureRequested.get()) {
            recording.set(false)
            return false
        }
        return true
    }

    fun isRecording(): Boolean = recording.get()

    fun cancel() {
        captureRequested.set(false)
        recording.set(false)
    }
}


/**
 * Prevents live Whisper hypotheses from repeatedly replacing words that were
 * already shown. A final full-audio transcript is still allowed to correct them.
 */
internal object WhisperPartialTranscriptPolicy {
    fun shouldReplace(current: String, candidate: String): Boolean {
        val next = normalize(candidate)
        if (next.isBlank()) return false
        val previous = normalize(current)
        if (previous.isBlank()) return true
        return next.length > previous.length && next.startsWith("$previous ")
    }

    private fun normalize(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .replace('ي', 'ی')
            .replace('ك', 'ک')
            .replace("\u200c", " ")
            .replace(Regex("[\\p{Punct}\\p{P}؟،؛…]+"), " ")
            .replace(Regex("[\\s\\p{Z}]+"), " ")
            .trim()
}
