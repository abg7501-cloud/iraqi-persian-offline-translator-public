package com.iraqipersian.translator

import org.junit.Assert.assertEquals
import org.junit.Test

class OfflineSpeechLanguageTest {
    @Test fun mapsIraqiArabicInputToArabicModelLanguage() {
        assertEquals("ar", OfflineSpeechLanguage.whisperCode(true))
    }

    @Test fun mapsPersianInputToPersianModelLanguage() {
        assertEquals("fa", OfflineSpeechLanguage.whisperCode(false))
    }
}
