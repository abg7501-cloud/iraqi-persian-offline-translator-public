package com.iraqipersian.translator

/**
 * Contract for an on-device translation backend.
 *
 * Implementations must not access the network.
 * MainActivity currently orchestrates the reviewed phrasebook first and the
 * experimental NLLB ONNX runtime for unknown input. This interface is only
 * the safe phrasebook fallback when no NLLB package is installed.
 */
interface OfflineTranslationEngine {
    fun translate(input: String, iraqiToPersian: Boolean): String
}

/**
 * Current safe fallback. This is a limited phrasebook, not a full translator.
 */
object PhrasebookTranslationEngine : OfflineTranslationEngine {
    override fun translate(input: String, iraqiToPersian: Boolean): String =
        OfflinePhrasebook.translate(input, iraqiToPersian)
}
