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

    /** Exact region is preferred; same-language regional/generic voices are a safe offline fallback. */
    fun isCompatibleLanguage(requestedTag: String, availableTag: String): Boolean {
        val requestedLanguage = canonicalTag(requestedTag).substringBefore('-')
        val availableLanguage = canonicalTag(availableTag).substringBefore('-')
        return requestedLanguage.isNotEmpty() && requestedLanguage == availableLanguage
    }

    /** A voice is eligible only when it is offline and speaks the requested language. */
    fun containsCompatibleOfflineVoice(
        requestedTag: String,
        voices: Collection<SpeechVoiceDescriptor>
    ): Boolean = voices.any { voice ->
        !voice.requiresNetwork && isCompatibleLanguage(requestedTag, voice.localeTag)
    }

    private fun canonicalTag(tag: String): String =
        tag.trim().replace('_', '-').lowercase(java.util.Locale.ROOT)
}
