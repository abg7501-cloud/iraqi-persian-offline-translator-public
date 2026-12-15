package com.iraqipersian.translator

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SpeechLocaleSupportTest {
    @Test
    fun acceptsExactRegionalLocale() {
        assertTrue(SpeechLocaleSupport.containsExactLocale("ar-IQ", listOf("fa-IR", "ar-IQ")))
    }

    @Test
    fun matchesLocaleTagsWithoutCaseSensitivity() {
        assertTrue(SpeechLocaleSupport.containsExactLocale("fa-IR", listOf("FA-ir")))
    }

    @Test
    fun normalizesUnderscoreSeparatorsUsedBySomeServices() {
        assertTrue(SpeechLocaleSupport.containsExactLocale("ar-IQ", listOf("ar_IQ")))
    }

    @Test
    fun doesNotTreatGenericLanguageAsInstalledRegionalLocale() {
        assertFalse(SpeechLocaleSupport.containsExactLocale("ar-IQ", listOf("ar")))
        assertFalse(SpeechLocaleSupport.containsExactLocale("fa-IR", listOf("fa")))
    }

    @Test
    fun doesNotAcceptDifferentRegionalVariantOrParentLocale() {
        assertFalse(SpeechLocaleSupport.containsExactLocale("ar-IQ", listOf("ar-SA", "ar-IQ-extra")))
    }

    @Test
    fun rejectsBlankRequestedOrAvailableTags() {
        assertFalse(SpeechLocaleSupport.containsExactLocale(" ", listOf("ar-IQ")))
        assertFalse(SpeechLocaleSupport.containsExactLocale("ar-IQ", listOf("", "   ")))
    }

    @Test
    fun acceptsOnlyExactRegionalVoicesThatDoNotRequireNetwork() {
        assertTrue(
            SpeechLocaleSupport.containsExactOfflineVoice(
                "ar-IQ",
                listOf(
                    SpeechVoiceDescriptor("ar", false),
                    SpeechVoiceDescriptor("ar-SA", false),
                    SpeechVoiceDescriptor("ar-IQ", true),
                    SpeechVoiceDescriptor("ar-IQ", false)
                )
            )
        )
    }

    @Test
    fun rejectsGenericRegionalMismatchAndNetworkOnlyVoices() {
        assertFalse(
            SpeechLocaleSupport.containsExactOfflineVoice(
                "ar-IQ",
                listOf(
                    SpeechVoiceDescriptor("ar", false),
                    SpeechVoiceDescriptor("ar-SA", false),
                    SpeechVoiceDescriptor("ar-IQ", true)
                )
            )
        )
    }
}
