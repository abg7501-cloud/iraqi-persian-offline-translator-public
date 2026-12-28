package com.iraqipersian.translator

import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class NllbOnnxRuntimeInstrumentedTest {
    @Test
    fun loadsPinnedModelAndTranslatesBothDirectionsOffline() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val modelDirectory = java.io.File(
            java.io.File(context.filesDir, "model-candidates"),
            NllbCandidatePackage.PACKAGE_ID
        )
        val verification = NllbCandidatePackage.verifyInstalledPackage(modelDirectory)
        assertTrue("Pinned NLLB package must be present and hash-verified: ${verification.errors}", verification.isValid)

        NllbOnnxTranslator.open(modelDirectory).use { translator ->
            // Runtime smoke assertions deliberately check successful inference only.
            // Non-empty output is not evidence that the generated text is idiomatic Iraqi.
            val iraqiGreeting = translator.translate(
                "شلونك؟",
                iraqiToPersian = true,
                maxNewTokens = 32
            )
            val iraqiQuestion = translator.translate(
                "وين رايح؟",
                iraqiToPersian = true,
                maxNewTokens = 32
            )
            val persianGreeting = translator.translate(
                "حالت چطوره؟",
                iraqiToPersian = false,
                maxNewTokens = 32
            )
            // Regression guard for the reported symptom: a multi-sentence input
            // must not silently collapse to a translation of only its final sentence.
            val multiSentencePersian = translator.translate(
                "سلام. من امروز به بازار می‌روم.",
                iraqiToPersian = false,
                maxNewTokens = 96
            )
            val finalSentenceOnly = translator.translate(
                "من امروز به بازار می‌روم.",
                iraqiToPersian = false,
                maxNewTokens = 96
            )

            assertFalse("Iraqi greeting inference returned an empty string", iraqiGreeting.isBlank())
            assertFalse("Iraqi question inference returned an empty string", iraqiQuestion.isBlank())
            assertFalse("Persian-to-Iraqi inference returned an empty string", persianGreeting.isBlank())
            assertFalse("Multi-sentence Persian-to-Iraqi inference returned an empty string", multiSentencePersian.isBlank())
            assertTrue(
                "The full multi-sentence input should not collapse to the final sentence alone: full='$multiSentencePersian', final='$finalSentenceOnly'",
                multiSentencePersian.trim() != finalSentenceOnly.trim()
            )

            android.util.Log.i("NllbRuntimeSmoke", "acm_Arab => pes_Arab [شلونك؟]: $iraqiGreeting")
            android.util.Log.i("NllbRuntimeSmoke", "acm_Arab => pes_Arab [وين رايح؟]: $iraqiQuestion")
            android.util.Log.i("NllbRuntimeSmoke", "pes_Arab => acm_Arab [حالت چطوره؟]: $persianGreeting")
        }
    }
}
