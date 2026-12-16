package com.iraqipersian.translator

import android.Manifest
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class OfflineSpeechCaptureInstrumentedTest {
    @Test
    fun startsMicrophoneCaptureAndRunsLocalTranscriptionWithoutNetwork() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.RECORD_AUDIO
        )

        val recordingStarted = CountDownLatch(1)
        val transcriptionFinished = CountDownLatch(1)
        val errorMessage = AtomicReference<String?>(null)
        val controller = OfflineSpeechController(
            context = context,
            onResult = { _, _ -> transcriptionFinished.countDown() },
            onError = { message ->
                errorMessage.set(message)
                transcriptionFinished.countDown()
            },
            onRecordingChanged = { recording ->
                if (recording) recordingStarted.countDown()
            }
        )

        try {
            controller.start(forTop = false, isIraqi = false)
            assertTrue(
                "AudioRecord should start after the bundled Whisper model is loaded",
                recordingStarted.await(90, TimeUnit.SECONDS)
            )
            Thread.sleep(1000)
            controller.stop()
            assertTrue(
                "Local Whisper inference should finish after microphone capture stops",
                transcriptionFinished.await(120, TimeUnit.SECONDS)
            )
            assertFalse(
                "The emulator should provide at least 0.5 seconds of captured PCM",
                errorMessage.get() == "صدای کافی ضبط نشد؛ دوباره تلاش کن."
            )
        } finally {
            controller.close()
        }
    }
}
