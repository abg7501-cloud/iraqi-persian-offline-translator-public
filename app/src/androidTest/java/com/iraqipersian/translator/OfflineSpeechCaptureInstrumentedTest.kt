package com.iraqipersian.translator

import android.Manifest
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import java.util.concurrent.atomic.AtomicReference

@RunWith(AndroidJUnit4::class)
class OfflineSpeechCaptureInstrumentedTest {
    @Test
    fun startsAndStopsMicrophoneCaptureLocallyWithoutNetwork() {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val context = instrumentation.targetContext
        instrumentation.uiAutomation.grantRuntimePermission(
            context.packageName,
            Manifest.permission.RECORD_AUDIO
        )

        val recordingStarted = CountDownLatch(1)
        val operationFinished = CountDownLatch(1)
        val recordingStopped = CountDownLatch(1)
        val errorMessage = AtomicReference<String?>(null)
        val sawRecordingStart = AtomicBoolean(false)
        val controller = OfflineSpeechController(
            context = context,
            onPartialResult = { _, _ -> },
            onResult = { _, _ -> operationFinished.countDown() },
            onError = { message ->
                errorMessage.set(message)
                operationFinished.countDown()
            },
            onRecordingChanged = { recording ->
                if (recording) {
                    sawRecordingStart.set(true)
                    recordingStarted.countDown()
                } else if (sawRecordingStart.get()) {
                    recordingStopped.countDown()
                }
            }
        )

        try {
            controller.start(forTop = false, isIraqi = false)
            assertTrue(
                "AudioRecord should start after the bundled Whisper model is loaded",
                recordingStarted.await(90, TimeUnit.SECONDS)
            )
            // Stop before the 500 ms minimum so the emulator need not synthesize human speech.
            Thread.sleep(150)
            controller.stop()
            assertTrue(
                "Stopping microphone capture should complete promptly",
                operationFinished.await(30, TimeUnit.SECONDS)
            )
            assertEquals("صدای کافی ضبط نشد؛ دوباره تلاش کن.", errorMessage.get())
            assertTrue(
                "The recording indicator should return to idle after capture stops",
                recordingStopped.await(10, TimeUnit.SECONDS)
            )
        } finally {
            controller.close()
        }
    }
}
