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
 * Live, local microphone capture with periodic Whisper partial hypotheses.
 * Audio remains in memory; no network or persistent audio files are used.
 */
internal class OfflineSpeechController(
    context: Context,
    private val onPartialResult: (Boolean, String) -> Unit,
    private val onResult: (Boolean, String) -> Unit,
    private val onError: (String) -> Unit,
    private val onRecordingChanged: (Boolean) -> Unit
) {
    companion object {
        private const val SAMPLE_RATE = 16000
        private const val MAX_SECONDS = 30
        private const val PARTIAL_INTERVAL_MS = 2500L
        private const val MIN_PARTIAL_SAMPLES = SAMPLE_RATE * 2
        private const val MODEL_SHA256 = "60ed5bc3dd14eea856493d334349b405782ddcaf0028d4b5df4088345fba2efe"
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
        val thread = Thread {
            var localRecorder: AudioRecord? = null
            var inferenceThread: Thread? = null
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
                val sampleLock = Any()
                var sampleCount = 0
                val language = OfflineSpeechLanguage.whisperCode(isIraqi)

                // Recognition runs separately so slow model inference never blocks microphone reads.
                inferenceThread = Thread {
                    var lastDecodedCount = 0
                    var lastPartial = ""
                    try {
                        while (captureState.isCaptureRequested() && !closed) {
                            Thread.sleep(PARTIAL_INTERVAL_MS)
                            val snapshot = synchronized(sampleLock) {
                                if (sampleCount >= MIN_PARTIAL_SAMPLES &&
                                    sampleCount - lastDecodedCount >= MIN_PARTIAL_SAMPLES
                                ) {
                                    samples.copyOf(sampleCount).also { lastDecodedCount = sampleCount }
                                } else null
                            } ?: continue
                            val partial = native.transcribe(modelContext, snapshot, language).trim()
                            if (partial.isNotBlank() && partial != lastPartial && !closed) {
                                lastPartial = partial
                                main.post { if (!closed) onPartialResult(forTop, partial) }
                            }
                        }
                        val finalAudio = synchronized(sampleLock) { samples.copyOf(sampleCount) }
                        if (!closed) {
                            if (finalAudio.size >= SAMPLE_RATE / 2) {
                                val transcript = native.transcribe(modelContext, finalAudio, language).trim()
                                if (transcript.isBlank()) {
                                    main.post { if (!closed) onError("متنی از صدا تشخیص داده نشد؛ نزدیک‌تر و واضح‌تر صحبت کن.") }
                                } else {
                                    main.post { if (!closed) onResult(forTop, transcript) }
                                }
                            } else {
                                main.post { if (!closed) onError("صدای کافی ضبط نشد؛ دوباره تلاش کن.") }
                            }
                        }
                    } catch (error: Exception) {
                        captureState.cancel()
                        runCatching { recorder?.stop() }
                        if (!closed) main.post { onError(error.message ?: "تشخیص زندهٔ گفتار ناموفق بود.") }
                    }
                }.apply { name = "offline-whisper-live"; start() }

                val shortBuffer = ShortArray(2048)
                val deadline = System.currentTimeMillis() + MAX_SECONDS * 1000L
                while (captureState.isCaptureRequested() && !closed &&
                    System.currentTimeMillis() < deadline
                ) {
                    val read = localRecorder.read(shortBuffer, 0, shortBuffer.size, AudioRecord.READ_NON_BLOCKING)
                    if (read > 0) {
                        synchronized(sampleLock) {
                            val available = samples.size - sampleCount
                            val copied = minOf(read, available)
                            for (index in 0 until copied) {
                                samples[sampleCount + index] = shortBuffer[index] / 32768.0f
                            }
                            sampleCount += copied
                            if (copied < read) captureState.cancel()
                        }
                    } else if (read == 0) {
                        Thread.sleep(10)
                    } else if (captureState.isCaptureRequested() && !closed) {
                        throw IllegalStateException("خواندن صدای میکروفون ناموفق بود.")
                    }
                }
                captureState.cancel()
                runCatching { localRecorder.stop() }
                localRecorder.release()
                localRecorder = null
                recorder = null
                inferenceThread.join()
                if (!closed && System.currentTimeMillis() >= deadline) {
                    main.post { if (!closed) onError("ضبط پس از ۳۰ ثانیه متوقف شد؛ برای ادامه دوباره میکروفون را روشن کن.") }
                }
            } catch (error: Exception) {
                captureState.cancel()
                runCatching { inferenceThread?.join() }
                if (!closed) main.post { onError(error.message ?: "تشخیص گفتار ناموفق بود.") }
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
        thread.name = "offline-audio-capture"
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
        val target = File(appContext.filesDir, "whisper/ggml-base.bin")
        if (target.isFile && sha256(target) == MODEL_SHA256) return target
        target.parentFile?.mkdirs()
        appContext.assets.open("whisper/ggml-base.bin").use { input ->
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
