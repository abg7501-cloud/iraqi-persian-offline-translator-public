package com.iraqipersian.translator

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class OfflineSpeechNativeInstrumentedTest {
    @Test
    fun packagesNativeWhisperLibraryAndMultilingualModelAsset() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val modelSize = context.assets.open("whisper/ggml-tiny.bin").use { input ->
            val buffer = ByteArray(8192)
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                total += read
            }
            total
        }
        assertTrue("Bundled multilingual Whisper model must be present", modelSize > 50_000_000L)
        WhisperNative() // Loads the packaged Android JNI library.
    }
}
