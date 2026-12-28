package com.iraqipersian.translator

import android.widget.EditText
import android.widget.TextView
import androidx.test.core.app.ActivityScenario
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

/**
 * End-to-end UI-path tests for the actual Activity translation action.
 *
 * The screen opens its editor in a dialog, so these tests invoke the same
 * private Activity action used by the dialog after setting the visible fields.
 * Translation itself still runs on the Activity's worker thread; assertions
 * wait for the UI-thread result rather than testing only the phrasebook class.
 */
@RunWith(AndroidJUnit4::class)
class MainActivityTranslationFlowTest {

    @Test
    fun translatesIraqiInputIntoPersianAndUpdatesResultAndHistory() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                editor(activity, "top").setText("شلونك؟")
                invoke(activity, "translateFrom", true)
            }

            awaitUiResult(scenario, { it == "حالت چطوره؟" }) { activity ->
                assertEquals("حالت چطوره؟", editor(activity, "bottom").text.toString())
                assertEquals("حالت چطوره؟", textView(activity, "resultBubble").text.toString())
                val prefs = activity.getSharedPreferences("translator_saved_items", 0)
                assertTrue(prefs.all.values.any { it.toString().contains("شلونك؟") })
            }
        }
    }

    @Test
    fun translatesPersianInputIntoIraqiAndUpdatesResult() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                editor(activity, "bottom").setText("حالت چطوره؟")
                invoke(activity, "translateFrom", false)
            }

            awaitUiResult(scenario, { it == "شلونك؟" }) { activity ->
                assertEquals("شلونك؟", editor(activity, "top").text.toString())
                assertEquals("شلونك؟", textView(activity, "resultBubble").text.toString())
                invoke(activity, "copyLatestTranslation")
                val clipboard = activity.getSystemService(android.content.Context.CLIPBOARD_SERVICE)
                    as android.content.ClipboardManager
                assertEquals(
                    "The result copy action must copy the translated Arabic text",
                    "شلونك؟",
                    clipboard.primaryClip?.getItemAt(0)?.text?.toString()
                )
                assertEquals("کپی متن ترجمه‌شده", textView(activity, "resultCopyAction").contentDescription)
                assertEquals(
                    "اشتراک‌گذاری متن ترجمه‌شده",
                    textView(activity, "resultShareAction").contentDescription
                )
            }
        }
    }

    @Test
    fun translatesFormalPersianGreetingThroughReviewedIraqiPhrasebook() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                editor(activity, "bottom").setText("حال شما چطوره؟")
                invoke(activity, "translateFrom", false)
            }

            awaitUiResult(scenario, { it == "شلونك؟" }) { activity ->
                assertEquals("شلونك؟", editor(activity, "top").text.toString())
                assertEquals("شلونك؟", textView(activity, "resultBubble").text.toString())
            }
        }
    }

    @Test
    fun swapsLanguageDirectionAndTranslatesFromTheNewTopField() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                invoke(activity, "swapLanguages")
                editor(activity, "top").setText("حالت چطوره؟")
                invoke(activity, "translateFrom", true)
            }

            awaitUiResult(scenario, { it == "شلونك؟" }) { activity ->
                assertEquals("شلونك؟", editor(activity, "bottom").text.toString())
                assertEquals("شلونك؟", textView(activity, "resultBubble").text.toString())
            }
        }
    }

    @Test
    fun unknownTextDoesNotPretendToHaveAReviewedPhrasebookTranslation() {
        // Temporarily move, rather than delete, the model staged by CI. The
        // NLLB runtime instrumentation test runs later in the same process suite;
        // the finally block below restores the exact staged package.
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        val modelDirectory = java.io.File(
            java.io.File(context.filesDir, "model-candidates"),
            NllbCandidatePackage.PACKAGE_ID
        )
        val backupDirectory = java.io.File(
            modelDirectory.parentFile,
            "${NllbCandidatePackage.PACKAGE_ID}.phrasebook-test-backup"
        )
        val hadModel = modelDirectory.exists()
        if (hadModel) {
            backupDirectory.deleteRecursively()
            check(modelDirectory.renameTo(backupDirectory)) {
                "Could not isolate staged NLLB package for phrasebook-only test"
            }
        }

        try {
            ActivityScenario.launch(MainActivity::class.java).use { scenario ->
                scenario.onActivity { activity ->
                    activity.getSharedPreferences("translator_saved_items", 0)
                        .edit().remove("history").apply()
                    editor(activity, "top").setText("عبارت کاملاً ناشناخته")
                    invoke(activity, "translateFrom", true)
                }

                awaitUiResult(
                    scenario,
                    { it == OfflinePhrasebook.UNKNOWN_TRANSLATION_MESSAGE }
                ) { activity ->
                    assertEquals("", editor(activity, "bottom").text.toString())
                    assertEquals(
                        OfflinePhrasebook.UNKNOWN_TRANSLATION_MESSAGE,
                        textView(activity, "resultBubble").text.toString()
                    )
                    val history = activity.getSharedPreferences("translator_saved_items", 0)
                        .getString("history", "[]")
                    assertEquals("[]", history)
                }
            }
        } finally {
            if (hadModel) {
                modelDirectory.deleteRecursively()
                check(backupDirectory.renameTo(modelDirectory)) {
                    "Could not restore staged NLLB package after phrasebook-only test"
                }
            }
        }
    }

    @Test
    fun unknownLiveSpeechPreviewDoesNotStartExpensiveNllbGeneration() {
        ActivityScenario.launch(MainActivity::class.java).use { scenario ->
            scenario.onActivity { activity ->
                editor(activity, "bottom").setText("این یک جملهٔ آزمایشی ناشناخته است")
                invoke(activity, "translateFrom", false, false, true)

                val inProgress = MainActivity::class.java
                    .getDeclaredField("translationInProgress")
                    .apply { isAccessible = true }
                    .get(activity) as java.util.concurrent.atomic.AtomicBoolean
                assertFalse("Unknown partial speech must not start NLLB inference", inProgress.get())
                assertEquals("", editor(activity, "top").text.toString())
            }
        }
    }

    private fun editor(activity: MainActivity, name: String): EditText =
        field(activity, name) as EditText

    private fun textView(activity: MainActivity, name: String): TextView =
        field(activity, name) as TextView

    private fun field(activity: MainActivity, name: String): Any {
        val member = MainActivity::class.java.getDeclaredField(name)
        member.isAccessible = true
        return requireNotNull(member.get(activity))
    }

    private fun invoke(activity: MainActivity, name: String, vararg args: Any) {
        val method = MainActivity::class.java.declaredMethods.first {
            it.name == name && it.parameterCount == args.size
        }
        method.isAccessible = true
        method.invoke(activity, *args)
    }

    private fun awaitUiResult(
        scenario: ActivityScenario<MainActivity>,
        expectedResult: (String) -> Boolean,
        assertion: (MainActivity) -> Unit
    ) {
        val instrumentation = InstrumentationRegistry.getInstrumentation()
        val deadline = android.os.SystemClock.uptimeMillis() + 8_000L
        var lastFailure: AssertionError? = null
        while (android.os.SystemClock.uptimeMillis() < deadline) {
            instrumentation.waitForIdleSync()
            var complete = false
            scenario.onActivity { activity ->
                val bubble = textView(activity, "resultBubble").text.toString()
                if (expectedResult(bubble)) {
                    try {
                        assertion(activity)
                        complete = true
                    } catch (error: AssertionError) {
                        lastFailure = error
                    }
                }
            }
            if (complete) return
            android.os.SystemClock.sleep(50)
        }
        throw lastFailure ?: AssertionError("Translation did not update the target field and result bubble within 8 seconds")
    }
}
