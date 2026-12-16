package com.iraqipersian.translator

import android.content.Context
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Handler
import android.os.Looper
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.atomic.AtomicBoolean

/**
 * Explicit, bounded microphone capture followed by local whisper.cpp inference.
 * Raw audio stays in memory; the model is bundled in the APK and copied to app-private storage.
 */
internal class OfflineSpeechController(
    context: Context,
    private val onResult: (Boolean, String) -> Unit,
    private val onError: (String) -> Unit,
    private val onRecordingChanged: (Boolean) -> Unit
) {
    companion object {
        private const val SAMPLE_RATE = 16000
        private const val MAX_SECONDS = 20
        private const val MODEL_SHA256 = "be07e048e1e599ad46341c8d2a135645097a538221678b7acdd1b1919c6e1b21"
    }

    private val appContext = context.applicationContext
    private val main = Handler(Looper.getMainLooper())
    private val native = WhisperNative()
    private val busy = AtomicBoolean(false)
    private val captureState = OfflineSpeechCaptureState()
    @Volatile private var recorder: AudioRecord? = null
    @Volatile private var worker: Thread? = null
    @Volatile private var modelContext: Long = 0L
    @Volatile private var closed = false

    val isBusy: Boolean get() = busy.get()
    val isModelLoaded: Boolean get() = modelContext != 0L
    val isRecording: Boolean get() = captureState.isRecording()
    val isCapturePending: Boolean get() = captureState.isCaptureRequested()

    fun start(forTop: Boolean, isIraqi: Boolean) {
        if (closed || !busy.compareAndSet(false, true)) return
        if (!captureState.requestStart()) {
            busy.set(false)
            return
        }
        main.post { onRecordingChanged(false) }
        val thread = Thread {
            var localRecorder: AudioRecord? = null
            try {
                check(!closed) { "برنامه در حال بسته‌شدن است." }
                val model = bundledModelFile()
                if (modelContext == 0L) {
                    modelContext = native.loadModel(model.absolutePath)
                    check(modelContext != 0L) { "بارگذاری مدل تشخیص گفتار ناموفق بود." }
                }
                if (!captureState.isCaptureRequested() || closed) return@Thread

                val minBytes = AudioRecord.getMinBufferSize(
                    SAMPLE_RATE, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT
                )
                check(minBytes > 0) { "ضبط صدا روی این دستگاه پشتیبانی نمی‌شود." }
                localRecorder = AudioRecord(
                    MediaRecorder.AudioSource.VOICE_RECOGNITION,
                    SAMPLE_RATE,
                    AudioFormat.CHANNEL_IN_MONO,
                    AudioFormat.ENCODING_PCM_16BIT,
                    maxOf(minBytes, SAMPLE_RATE * 2)
                )
                check(localRecorder.state == AudioRecord.STATE_INITIALIZED) { "میکروفون آماده نشد." }
                recorder = localRecorder
                localRecorder.startRecording()
                if (!captureState.markRecordingStarted()) {
                    runCatching { localRecorder.stop() }
                    localRecorder.release()
                    localRecorder = null
                    recorder = null
                    return@Thread
                }
                main.post { if (!closed) onRecordingChanged(true) }

                val samples = FloatArray(SAMPLE_RATE * MAX_SECONDS)
                val shortBuffer = ShortArray(2048)
                var count = 0
                val deadline = System.currentTimeMillis() + MAX_SECONDS * 1000L
                while (captureState.isCaptureRequested() && !closed && count < samples.size &&
                    System.currentTimeMillis() < deadline
                ) {
                    val read = localRecorder.read(
                        shortBuffer,
                        0,
                        minOf(shortBuffer.size, samples.size - count),
                        AudioRecord.READ_NON_BLOCKING
                    )
                    if (read > 0) {
                        for (index in 0 until read) samples[count + index] = shortBuffer[index] / 32768.0f
                        count += read
                    } else if (read == 0) {
                        // Do not block the UI's stop action behind a pending AudioRecord read.
                        Thread.sleep(10)
                    } else {
                        if (captureState.isCaptureRequested() && !closed) {
                            throw IllegalStateException("خواندن صدای میکروفون ناموفق بود.")
                        }
                        break
                    }
                }
                captureState.cancel()
                runCatching { localRecorder.stop() }
                localRecorder.release()
                localRecorder = null
                recorder = null
                if (closed) return@Thread
                check(count >= SAMPLE_RATE / 2) { "صدای کافی ضبط نشد؛ دوباره تلاش کن." }

                val transcript = native.transcribe(
                    modelContext, samples.copyOf(count), OfflineSpeechLanguage.whisperCode(isIraqi)
                ).trim()
                if (transcript.isBlank()) {
                    main.post { if (!closed) onError("متنی از صدا تشخیص داده نشد.") }
                } else {
                    main.post { if (!closed) onResult(forTop, transcript) }
                }
            } catch (error: Exception) {
                main.post { if (!closed) onError(error.message ?: "تشخیص گفتار ناموفق بود.") }
            } finally {
                captureState.cancel()
                runCatching { localRecorder?.stop() }
                runCatching { localRecorder?.release() }
                recorder = null
                busy.set(false)
                main.post { if (!closed) onRecordingChanged(false) }
                if (closed) releaseModel()
            }
        }
        worker = thread
        thread.start()
    }

    fun stop() {
        captureState.cancel()
        runCatching { recorder?.stop() }
    }

    fun close() {
        closed = true
        stop()
        if (!busy.get()) releaseModel()
    }

    @Synchronized
    private fun releaseModel() {
        val current = modelContext
        if (current != 0L) {
            modelContext = 0L
            native.releaseModel(current)
        }
    }

    private fun bundledModelFile(): File {
        val target = File(appContext.filesDir, "whisper/ggml-tiny.bin")
        if (target.isFile && sha256(target) == MODEL_SHA256) return target
        target.parentFile?.mkdirs()
        appContext.assets.open("whisper/ggml-tiny.bin").use { input ->
            target.outputStream().use { output -> input.copyTo(output) }
        }
        check(sha256(target) == MODEL_SHA256) { "فایل مدل گفتار سالم نیست." }
        return target
    }

    private fun sha256(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }
}
