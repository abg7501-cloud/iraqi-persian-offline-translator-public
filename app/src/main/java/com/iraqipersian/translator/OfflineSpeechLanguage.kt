package com.iraqipersian.translator

internal object OfflineSpeechLanguage {
    fun whisperCode(isIraqiArabic: Boolean): String = if (isIraqiArabic) "ar" else "fa"
}
