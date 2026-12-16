package com.iraqipersian.translator

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotEquals
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OfflineSpeechNativeInstrumentedTest {
    @Test
    fun loadsBundledMultilingualWhisperModelOnAndroid() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val model = File(context.filesDir, "whisper-test/ggml-tiny.bin")
        model.parentFile?.mkdirs()
        context.assets.open("whisper/ggml-tiny.bin").use { input ->
            model.outputStream().use { output -> input.copyTo(output) }
        }

        val native = WhisperNative()
        val handle = native.loadModel(model.absolutePath)
        assertNotEquals("Bundled Whisper model should load on Android", 0L, handle)
        native.releaseModel(handle)
    }
}
