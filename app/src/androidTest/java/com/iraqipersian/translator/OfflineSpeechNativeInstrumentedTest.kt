package com.iraqipersian.translator

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File

@RunWith(AndroidJUnit4::class)
class OfflineSpeechNativeInstrumentedTest {
    @Test
    fun loadsBundledModelAndRunsLocalInferenceForPersianAndArabic() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val model = File(context.filesDir, "whisper-test/ggml-tiny.bin")
        model.parentFile?.mkdirs()
        context.assets.open("whisper/ggml-tiny.bin").use { input ->
            model.outputStream().use { output -> input.copyTo(output) }
        }

        val native = WhisperNative()
        val handle = native.loadModel(model.absolutePath)
        assertNotEquals("Whisper model should load from the bundled asset", 0L, handle)
        try {
            val silence = FloatArray(16000)
            assertNotNull(native.transcribe(handle, silence, "fa"))
            assertNotNull(native.transcribe(handle, silence, "ar"))
        } finally {
            native.releaseModel(handle)
        }
    }
}
