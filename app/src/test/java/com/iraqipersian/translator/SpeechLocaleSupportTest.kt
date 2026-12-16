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
    fun acceptsSameLanguageOfflineFallbackWhenExactRegionIsMissing() {
        assertTrue(SpeechLocaleSupport.isCompatibleLanguage("ar-IQ", "ar-SA"))
        assertTrue(SpeechLocaleSupport.isCompatibleLanguage("ar-IQ", "ar"))
        assertTrue(SpeechLocaleSupport.isCompatibleLanguage("fa-IR", "fa"))
    }

    @Test
    fun rejectsDifferentLanguagesAsFallback() {
        assertFalse(SpeechLocaleSupport.isCompatibleLanguage("ar-IQ", "fa-IR"))
        assertFalse(SpeechLocaleSupport.isCompatibleLanguage("fa-IR", "en-US"))
    }

    @Test
    fun acceptsOnlyOfflineVoicesInRequestedLanguage() {
        assertTrue(
            SpeechLocaleSupport.containsCompatibleOfflineVoice(
                "ar-IQ",
                listOf(
                    SpeechVoiceDescriptor("ar-SA", false),
                    SpeechVoiceDescriptor("ar-IQ", true)
                )
            )
        )
        assertFalse(
            SpeechLocaleSupport.containsCompatibleOfflineVoice(
                "ar-IQ",
                listOf(
                    SpeechVoiceDescriptor("fa-IR", false),
                    SpeechVoiceDescriptor("ar-IQ", true)
                )
            )
        )
    }
    @Test
    fun prefersExactRegionalOfflineVoiceOverEarlierFallbackVoices() {
        val voices = listOf(
            SpeechVoiceDescriptor("ar-SA", false),
            SpeechVoiceDescriptor("ar-IQ", false),
            SpeechVoiceDescriptor("ar", false)
        )
        assertTrue(SpeechLocaleSupport.selectOfflineVoiceIndex("ar-IQ", voices) == 1)
    }

    @Test
    fun fallsBackOnlyToSameLanguageOfflineVoice() {
        val voices = listOf(
            SpeechVoiceDescriptor("fa-IR", false),
            SpeechVoiceDescriptor("ar-SA", false),
            SpeechVoiceDescriptor("en-US", false)
        )
        assertTrue(SpeechLocaleSupport.selectOfflineVoiceIndex("ar-IQ", voices) == 1)
    }

    @Test
    fun rejectsNetworkExactVoiceAndUnrelatedOfflineVoices() {
        val voices = listOf(
            SpeechVoiceDescriptor("ar-IQ", true),
            SpeechVoiceDescriptor("fa-IR", false),
            SpeechVoiceDescriptor("en-US", false)
        )
        assertTrue(SpeechLocaleSupport.selectOfflineVoiceIndex("ar-IQ", voices) == null)
    }

    @Test
    fun prefersOfflineFallbackOverNetworkExactVoice() {
        val voices = listOf(
            SpeechVoiceDescriptor("ar-IQ", true),
            SpeechVoiceDescriptor("ar-SA", false)
        )
        assertTrue(SpeechLocaleSupport.selectOfflineVoiceIndex("ar-IQ", voices) == 1)
    }

}
