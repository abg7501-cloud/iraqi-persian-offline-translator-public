package com.iraqipersian.translator

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder

@RunWith(AndroidJUnit4::class)
class OfflineSpeechNativeInstrumentedTest {
    @Test
    fun loadsBundledMultilingualWhisperModelOnAndroid() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val model = copyBundledModel(context)
        val native = WhisperNative()
        val handle = native.loadModel(model.absolutePath)
        assertNotEquals("Bundled Whisper model should load on Android", 0L, handle)
        native.releaseModel(handle)
    }

    @Test
    fun transcribesGeneratedPersianAndArabicSpeechAudioOffline() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val model = copyBundledModel(context)
        val native = WhisperNative()
        val handle = native.loadModel(model.absolutePath)
        assertNotEquals("Whisper model must load before inference", 0L, handle)
        try {
            listOf(
                Triple("fa", "speech-fixtures/fa.wav", listOf("سلام", "کمک")),
                Triple("ar", "speech-fixtures/ar.wav", listOf("مرحبا", "السوق"))
            ).forEach { (language, assetPath, expectedParts) ->
                val testAssets = InstrumentationRegistry.getInstrumentation().context.assets
                val pcm = readMonoPcm16k(testAssets.open(assetPath).use { it.readBytes() })
                assertTrue("$language fixture must contain enough audio", pcm.size >= 8_000)
                val transcript = native.transcribe(handle, pcm, language).trim()
                assertTrue(
                    "Whisper must produce non-empty $language transcription from generated speech audio",
                    transcript.isNotBlank()
                )
                expectedParts.forEach { expected ->
                    assertTrue(
                        "$language final transcript should preserve '$expected' from the complete two-clause fixture; got: $transcript",
                        transcript.contains(expected, ignoreCase = true)
                    )
                }
            }
        } finally {
            native.releaseModel(handle)
        }
    }

    private fun copyBundledModel(context: android.content.Context): File {
        val model = File(context.filesDir, "whisper-test/ggml-base.bin")
        model.parentFile?.mkdirs()
        if (!model.isFile || model.length() < 1_000_000L) {
            context.assets.open("whisper/ggml-base.bin").use { input ->
                model.outputStream().use { output -> input.copyTo(output) }
            }
        }
        return model
    }

    /** Decode a PCM16 WAV and linearly resample it to Whisper's required 16 kHz mono float input. */
    private fun readMonoPcm16k(wav: ByteArray): FloatArray {
        require(wav.size >= 44) { "Speech fixture WAV is truncated" }
        val header = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN)
        require(String(wav, 0, 4, Charsets.US_ASCII) == "RIFF")
        require(String(wav, 8, 4, Charsets.US_ASCII) == "WAVE")

        var sampleRate = 0
        var channels = 0
        var bitsPerSample = 0
        var dataOffset = -1
        var dataLength = 0
        var offset = 12
        while (offset + 8 <= wav.size) {
            val chunkName = String(wav, offset, 4, Charsets.US_ASCII)
            val chunkLength = header.getInt(offset + 4).coerceAtLeast(0)
            val chunkData = offset + 8
            if (chunkData + chunkLength > wav.size) break
            when (chunkName) {
                "fmt " -> {
                    require(header.getShort(chunkData).toInt() == 1) { "Fixture must be PCM WAV" }
                    channels = header.getShort(chunkData + 2).toInt()
                    sampleRate = header.getInt(chunkData + 4)
                    bitsPerSample = header.getShort(chunkData + 14).toInt()
                }
                "data" -> {
                    dataOffset = chunkData
                    dataLength = chunkLength
                    break
                }
            }
            offset = chunkData + chunkLength + (chunkLength and 1)
        }
        require(channels == 1 && bitsPerSample == 16 && sampleRate > 0 && dataOffset >= 0) {
            "Fixture must be mono PCM16 WAV"
        }
        val sourceCount = dataLength / 2
        val source = FloatArray(sourceCount) { index ->
            header.getShort(dataOffset + index * 2).toFloat() / 32768.0f
        }
        val outputCount = (sourceCount * 16_000.0 / sampleRate).toInt()
        return FloatArray(outputCount) { index ->
            val position = index * sampleRate / 16_000.0
            val left = position.toInt().coerceIn(0, source.lastIndex)
            val right = (left + 1).coerceAtMost(source.lastIndex)
            val fraction = (position - left).toFloat()
            source[left] * (1f - fraction) + source[right] * fraction
        }
    }
}
