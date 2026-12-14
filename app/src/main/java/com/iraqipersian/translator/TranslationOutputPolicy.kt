package com.iraqipersian.translator

import java.text.Normalizer
import java.util.Locale

/**
 * Rejects a neural model response that merely echoes the source.
 *
 * This is a conservative UI safeguard, not a linguistic quality metric:
 * genuinely identical translations (for example, some names) are reported
 * as unverified rather than silently presented as a successful translation.
 */
object TranslationOutputPolicy {
    fun isUnchanged(source: String, output: String): Boolean =
        comparisonForm(source) == comparisonForm(output)

    private fun comparisonForm(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFKC)
            .replace('\u200c', ' ')
            .replace(Regex("[\\s\\p{Z}]+"), " ")
            .trim()
            .lowercase(Locale.ROOT)
}
