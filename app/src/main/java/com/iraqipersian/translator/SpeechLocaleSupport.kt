package com.iraqipersian.translator

/**
 * Conservative locale matching for offline speech support.
 * A generic language tag such as "ar" is not proof that a regional
 * request such as "ar-IQ" is installed and ready on-device.
 */
internal data class SpeechVoiceDescriptor(
    val localeTag: String,
    val requiresNetwork: Boolean
)

internal object SpeechLocaleSupport {
    fun containsExactLocale(requestedTag: String, availableTags: Collection<String>): Boolean {
        val requested = canonicalTag(requestedTag)
        if (requested.isEmpty()) return false
        return availableTags.any { canonicalTag(it) == requested }
    }

    /** A voice is eligible only when its full regional tag matches and it needs no network. */
    fun containsExactOfflineVoice(
        requestedTag: String,
        voices: Collection<SpeechVoiceDescriptor>
    ): Boolean = voices.any { voice ->
        !voice.requiresNetwork && containsExactLocale(requestedTag, listOf(voice.localeTag))
    }

    private fun canonicalTag(tag: String): String =
        tag.trim().replace('_', '-').lowercase(java.util.Locale.ROOT)
}
