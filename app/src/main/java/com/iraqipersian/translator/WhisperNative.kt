package com.iraqipersian.translator

/**
 * Small JNI boundary around whisper.cpp. Audio samples are mono 16 kHz floats.
 * The app never sends audio or transcripts to a network service.
 */
internal class WhisperNative {
    companion object {
        init {
            System.loadLibrary("translator_whisper")
        }
    }

    external fun loadModel(modelPath: String): Long
    external fun transcribe(context: Long, samples: FloatArray, language: String): String
    external fun releaseModel(context: Long)
}
