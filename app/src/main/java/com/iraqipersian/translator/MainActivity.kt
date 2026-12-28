package com.iraqipersian.translator

import android.app.Activity
import android.Manifest
import android.app.ActivityManager
import android.app.AlertDialog
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.database.Cursor
import android.net.Uri
import android.provider.DocumentsContract
import android.app.ProgressDialog
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.view.Gravity
import android.view.View
import android.view.inputmethod.InputMethodManager
import android.graphics.Color
import android.graphics.Typeface
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale
import java.io.File
import java.util.ArrayDeque
import java.util.concurrent.atomic.AtomicBoolean

class MainActivity : Activity() {
    private val translationEngine: OfflineTranslationEngine = PhrasebookTranslationEngine
    private val translationInProgress = AtomicBoolean(false)
    private val liveTranslationHandler = Handler(Looper.getMainLooper())
    private var liveTranslationRunnable: Runnable? = null
    private lateinit var offlineSpeech: OfflineSpeechController
    private var pendingSpeechTop: Boolean? = null
    private var activeSpeechTop: Boolean? = null
    private val nllbRuntimeLock = Any()
    private var textToSpeech: TextToSpeech? = null
    private var textToSpeechReady = false
    private var pendingSpeech: Pair<String, String>? = null
    @Volatile private var nllbTranslator: NllbOnnxTranslator? = null
    private val teal = Color.rgb(0, 91, 88)
    private val gold = Color.rgb(218, 169, 65)
    private val cream = Color.rgb(255, 249, 235)
    private lateinit var top: EditText
    private lateinit var bottom: EditText
    private lateinit var topLabel: TextView
    private lateinit var bottomLabel: TextView
    private lateinit var topMic: TextView
    private lateinit var bottomMic: TextView
    private var iraqiAtTop = true
    private var latestResultText = ""
    private var latestSourceText = ""
    private var latestResultAtTop = false
    private val modelPackagePickerRequest = 4120
    private var modelImportCancelled: AtomicBoolean? = null
    private var modelDiscoveryCancelled: AtomicBoolean? = null
    private var importingNllbPackage = false
    private lateinit var historyContainer: LinearLayout
    private lateinit var favoritesContainer: LinearLayout
    private lateinit var resultBubble: TextView
    private lateinit var resultCopyAction: TextView
    private lateinit var resultShareAction: TextView
    private var latestTranslationReady = false
    private val savedPrefs by lazy { getSharedPreferences("translator_saved_items", Context.MODE_PRIVATE) }

    companion object {
        private const val SPEECH_PERMISSION_REQUEST = 4130
        private const val STATE_TOP = "translator_state_top"
        private const val STATE_BOTTOM = "translator_state_bottom"
        private const val STATE_IRAQI_AT_TOP = "translator_state_iraqi_at_top"
        private const val STATE_LATEST_RESULT = "translator_state_latest_result"
        private const val STATE_LATEST_RESULT_TOP = "translator_state_latest_result_top"
        private const val STATE_LATEST_SOURCE = "translator_state_latest_source"
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = teal
        window.navigationBarColor = Color.WHITE
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            window.decorView.systemUiVisibility = window.decorView.systemUiVisibility or View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR
        }
        createUi()
        offlineSpeech = OfflineSpeechController(
            this,
            onPartialResult = { forTop, transcript ->
                val source = if (forTop) top else bottom
                // Partial Whisper hypotheses may revise earlier words. Only display
                // a strictly growing prefix; the final transcript below can correct it.
                if (WhisperPartialTranscriptPolicy.shouldReplace(source.text.toString(), transcript)) {
                    source.setText(transcript)
                }
            },
            onResult = { forTop, transcript ->
                liveTranslationRunnable?.let(liveTranslationHandler::removeCallbacks)
                val source = if (forTop) top else bottom
                // Always accept the final full-audio decode, even when it corrects
                // an earlier partial hypothesis.
                source.setText(transcript)
                clearLatestResult()
                toast("گفتار نهایی شد؛ ترجمهٔ کامل می‌شود…")
                val finalizeTranslation = object : Runnable {
                    override fun run() {
                        if (isFinishing || isDestroyed) return
                        if (translationInProgress.get()) {
                            liveTranslationHandler.postDelayed(this, 300)
                        } else {
                            translateFrom(forTop, autoSpeak = true)
                        }
                    }
                }
                liveTranslationRunnable = finalizeTranslation
                liveTranslationHandler.post(finalizeTranslation)
            },
            onError = { message -> toast(message) },
            onRecordingChanged = { recording -> updateMicState(recording) }
        )
        if (savedInstanceState != null) {
            top.setText(savedInstanceState.getString(STATE_TOP, ""))
            bottom.setText(savedInstanceState.getString(STATE_BOTTOM, ""))
            iraqiAtTop = savedInstanceState.getBoolean(STATE_IRAQI_AT_TOP, true)
            updateLabels()
            latestResultText = savedInstanceState.getString(STATE_LATEST_RESULT, "").orEmpty()
            latestResultAtTop = savedInstanceState.getBoolean(STATE_LATEST_RESULT_TOP, false)
            latestSourceText = savedInstanceState.getString(STATE_LATEST_SOURCE, "").orEmpty()
            latestTranslationReady = latestResultText.isNotBlank() && latestSourceText.isNotBlank() &&
                (if (latestResultAtTop) top.text.toString() else bottom.text.toString()) == latestResultText
            if (latestResultText.isNotBlank()) showLatestText(latestResultText)
        }
    }

    private fun createUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(Color.WHITE)
        }
        setContentView(root)
        top = editor("متن عراقی را وارد کنید…").apply { minLines = 2; textSize = 17f; id = View.generateViewId() }
        bottom = editor("متن فارسی را وارد کنید…").apply { minLines = 2; textSize = 17f; id = View.generateViewId() }
        topLabel = label("عربی عراقی")
        bottomLabel = label("فارسی")

        // Upper, face-to-face panel: its contents are intentionally upside down,
        // matching the reference conversation screen.
        val upper = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setBackgroundColor(Color.rgb(0, 153, 136))
            setPadding(dp(20), dp(12), dp(20), dp(12))
        }
        val upperContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            rotation = 180f
        }
        topMic = TextView(this).apply {
            text = "🎙\nگفتار عراقی"
            contentDescription = "شروع یا پایان تشخیص گفتار آفلاین عربی عراقی"
            isFocusable = true
            isClickable = true
            textSize = 11f
            gravity = Gravity.CENTER
            setTextColor(teal)
            background = rounded(Color.WHITE, 18)
            setOnClickListener { listen(true) }
        }
        upperContent.addView(topMic, LinearLayout.LayoutParams(dp(58), dp(58)).apply {
            bottomMargin = dp(8)
        })
        upperContent.addView(topLabel, LinearLayout.LayoutParams(-1, dp(30)))
        upperContent.addView(top, LinearLayout.LayoutParams(-1, dp(96)))
        upperContent.addView(fieldActions(true), LinearLayout.LayoutParams(-1, dp(34)))
        upper.addView(upperContent, LinearLayout.LayoutParams(-1, -1))
        root.addView(upper, LinearLayout.LayoutParams(-1, 0, 0.35f))

        val lower = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setBackgroundColor(Color.WHITE)
            setPadding(dp(22), dp(12), dp(22), dp(7))
        }
        val tools = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        tools.addView(TextView(this).apply {
            text = "تاریخچه  ◴"
            contentDescription = "باز کردن تاریخچه ترجمه‌ها"
            isFocusable = true
            textSize = 16f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(0, 145, 130))
            background = rounded(Color.rgb(224, 244, 241), 100)
            setPadding(dp(16), dp(10), dp(16), dp(10))
            setOnClickListener { showSavedDialog(false) }
        }, LinearLayout.LayoutParams(dp(108), dp(48)))
        tools.addView(View(this), LinearLayout.LayoutParams(0, 1, 1f))
        tools.addView(toolText("▢  ⇄") { swapLanguages() }, LinearLayout.LayoutParams(dp(65), dp(52)))
        tools.addView(toolText("☷") { showMenu() }, LinearLayout.LayoutParams(dp(48), dp(52)))
        lower.addView(tools, LinearLayout.LayoutParams(-1, dp(50)))

        // Be explicit that NLLB inference is available but Iraqi-dialect quality
        // has not been validated; the phrasebook remains the reviewed path.
        val prototypeNotice = TextView(this).apply {
            text = "هشدار: ترجمهٔ عصبی NLLB آزمایشی است و طبیعی‌بودن لهجهٔ عراقی تأیید نشده؛ عبارت‌های واژه‌نامه بازبینی‌شده‌اند."
            textSize = 12f
            gravity = Gravity.CENTER
            setTextColor(Color.rgb(112, 78, 20))
            setBackgroundColor(Color.rgb(255, 246, 220))
            setPadding(dp(10), dp(7), dp(10), dp(7))
            contentDescription = text.toString()
        }
        lower.addView(prototypeNotice, LinearLayout.LayoutParams(-1, -2).apply {
            topMargin = dp(4)
            bottomMargin = dp(4)
        })

        resultBubble = TextView(this).apply {
            contentDescription = "آخرین متن ترجمه‌شده"
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
                accessibilityLiveRegion = View.ACCESSIBILITY_LIVE_REGION_POLITE
            }
            text = "برای شروع، متن را وارد کنید"
            textSize = 17f
            gravity = Gravity.CENTER
            minHeight = dp(42)
            maxLines = 5
            textDirection = View.TEXT_DIRECTION_FIRST_STRONG
            setTextColor(Color.BLACK)
            background = rounded(Color.WHITE, 20).also {
                it.setStroke(dp(1), Color.rgb(245, 245, 245))
            }
            elevation = dp(5).toFloat()
            setPadding(dp(12), dp(12), dp(12), dp(12))
            setOnClickListener { openTextEditor(latestResultAtTop) }
        }
        lower.addView(bottomLabel, LinearLayout.LayoutParams(-1, dp(30)))
        lower.addView(resultBubble, LinearLayout.LayoutParams(-1, -2).apply {
            leftMargin = dp(42)
            rightMargin = dp(42)
            topMargin = dp(7)
            bottomMargin = dp(3)
        })
        val resultActions = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        resultCopyAction = TextView(this).apply {
            text = "کپی ترجمه"
            contentDescription = "کپی متن ترجمه‌شده"
            isFocusable = true
            isClickable = true
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(teal)
            setOnClickListener { copyLatestTranslation() }
        }
        resultShareAction = TextView(this).apply {
            text = "اشتراک‌گذاری ترجمه"
            contentDescription = "اشتراک‌گذاری متن ترجمه‌شده"
            isFocusable = true
            isClickable = true
            textSize = 13f
            gravity = Gravity.CENTER
            setTextColor(teal)
            setOnClickListener { shareLatestTranslation() }
        }
        resultActions.addView(resultCopyAction, LinearLayout.LayoutParams(0, dp(34), 1f))
        resultActions.addView(resultShareAction, LinearLayout.LayoutParams(0, dp(34), 1f))
        lower.addView(resultActions, LinearLayout.LayoutParams(-1, dp(34)))
        lower.addView(bottom, LinearLayout.LayoutParams(-1, dp(76)))
        lower.addView(fieldActions(false), LinearLayout.LayoutParams(-1, dp(34)).apply {
            bottomMargin = dp(5)
        })

        bottomMic = TextView(this).apply {
            text = "🎙\nگفتار فارسی"
            contentDescription = "شروع یا پایان تشخیص گفتار آفلاین فارسی"
            isFocusable = true
            isClickable = true
            textSize = 14f
            gravity = Gravity.CENTER
            setTextColor(Color.WHITE)
            background = circle(teal).also {
                it.setStroke(dp(15), Color.rgb(235, 239, 238))
            }
            setOnClickListener { listen(false) }
        }
        lower.addView(bottomMic, LinearLayout.LayoutParams(dp(108), dp(108)).apply {
            gravity = Gravity.CENTER
            bottomMargin = dp(12)
        })

        val languages = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            layoutDirection = View.LAYOUT_DIRECTION_LTR
        }
        languages.addView(languageChip("عربي") { openTextEditor(iraqiAtTop) },
            LinearLayout.LayoutParams(0, dp(70), 1f))
        languages.addView(TextView(this).apply {
            text = "⇄"
            contentDescription = "جابه‌جایی زبان‌های دو کادر"
            isFocusable = true
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(Color.GRAY)
            setOnClickListener { swapLanguages() }
        }, LinearLayout.LayoutParams(dp(70), -1))
        languages.addView(languageChip("فارسی") { openTextEditor(!iraqiAtTop) },
            LinearLayout.LayoutParams(0, dp(80), 1f))
        lower.addView(languages, LinearLayout.LayoutParams(-1, dp(64)))

        val nav = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val navItems = listOf(
            Triple("🎙", "گفتار", 4),
            Triple("文", "ترجمه", 3),
            Triple("▣", "علاقه‌مندی", 1),
            Triple("☰", "بیشتر", 0)
        )
        navItems.forEach { (glyph, caption, action) ->
            val item = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                gravity = Gravity.CENTER
                isClickable = true
                isFocusable = true
                alpha = 1f
                setPadding(dp(2), dp(3), dp(2), dp(2))
                setOnClickListener {
                    when (action) {
                        0 -> showMenu()
                        1 -> showSavedDialog(true)
                        3 -> openTextEditor(true)
                        4 -> listen(false)
                    }
                }
            }
            item.addView(TextView(this).apply {
                text = glyph
                textSize = 23f
                gravity = Gravity.CENTER
                setTextColor(if (action == 4) Color.rgb(0, 145, 130) else Color.GRAY)
            }, LinearLayout.LayoutParams(-1, dp(30)))
            item.addView(TextView(this).apply {
                text = caption
                textSize = 11f
                maxLines = 1
                includeFontPadding = false
                gravity = Gravity.CENTER
                setTextColor(if (action == 4) Color.rgb(0, 145, 130) else Color.GRAY)
            }, LinearLayout.LayoutParams(-1, dp(20)))
            nav.addView(item, LinearLayout.LayoutParams(0, dp(58), 1f))
        }
        lower.addView(nav, LinearLayout.LayoutParams(-1, dp(76)))
        // Keep the conversation panel usable on short screens and with
        // larger system font/display scaling. Its contents can scroll instead
        // of being clipped by the weighted split layout.
        val lowerScroll = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
        }
        lowerScroll.addView(lower, android.widget.FrameLayout.LayoutParams(-1, -2))
        root.addView(lowerScroll, LinearLayout.LayoutParams(-1, 0, 0.65f))

        updateLabels()
        historyContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        favoritesContainer = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        refreshSavedSections()
    }

    private fun openTextEditor(editTop: Boolean) {
        val field = if (editTop) top else bottom
        val title = if (editTop) topLabel.text.toString() else bottomLabel.text.toString()
        val input = EditText(this).apply {
            setText(field.text)
            textSize = 18f
            minLines = 3
            gravity = Gravity.TOP or Gravity.RIGHT
            setPadding(dp(12), dp(12), dp(12), dp(12))
        }
        AlertDialog.Builder(this).setTitle(title).setView(input)
            .setPositiveButton("ترجمه") { _, _ ->
                field.setText(input.text)
                translateFrom(editTop)
            }
            .setNeutralButton("ذخیره متن") { _, _ ->
                field.setText(input.text)
                clearLatestResult()
            }
            .setNegativeButton("بستن", null).show()
    }

    private fun showLatestText(translatedText: String? = null) {
        if (!::resultBubble.isInitialized) return
        if (translatedText != null) latestResultText = translatedText
        val value = latestResultText.ifBlank {
            bottom.text.toString().ifBlank { top.text.toString() }
        }
        resultBubble.text = value.ifBlank { "برای ترجمه، متن را وارد کنید و گزینهٔ ترجمه را بزنید" }
    }

    private fun clearLatestResult() {
        latestResultText = ""
        latestSourceText = ""
        latestResultAtTop = false
        latestTranslationReady = false
        if (::resultBubble.isInitialized) {
            resultBubble.text = "برای ترجمه، متن را وارد کنید و گزینهٔ ترجمه را بزنید"
        }
    }

    private fun showMenu() {
        val options = arrayOf("ویرایش متن عراقی و ترجمه", "ویرایش متن فارسی و ترجمه",
            "پخش متن عراقی (در صورت وجود صدای آفلاین)", "پخش متن فارسی (در صورت وجود صدای آفلاین)", "کپی متن عراقی", "کپی متن فارسی",
            "اشتراک‌گذاری هر دو متن", "افزودن به علاقه‌مندی‌ها", "علاقه‌مندی‌ها", "پاک کردن هر دو متن", "وضعیت موتور ترجمهٔ آفلاین")
        AlertDialog.Builder(this).setItems(options) { _, which ->
            when (which) {
                0 -> openTextEditor(true)
                1 -> openTextEditor(false)
                2 -> speak(top.text.toString(), iraqiAtTop)
                3 -> speak(bottom.text.toString(), !iraqiAtTop)
                4 -> copy(top.text.toString())
                5 -> copy(bottom.text.toString())
                6 -> shareBoth()
                7 -> saveFavorite()
                8 -> showSavedDialog(true)
                9 -> {
                    top.text.clear()
                    bottom.text.clear()
                    clearLatestResult()
                }
                10 -> showModelPackageStatus()
            }
        }.show()
    }

    private fun showSavedDialog(favorites: Boolean) {
        val items = readItems(if (favorites) "favorites" else "history")
        if (items.length() == 0) {
            toast(if (favorites) "هنوز مورد علاقه‌ای ذخیره نشده است." else "تاریخچه خالی است.")
            return
        }
        val captions = Array(items.length()) { index ->
            val item = items.optJSONObject(index)
            if (item == null) "" else item.optString("source") + "  ⇄  " + item.optString("target")
        }
        AlertDialog.Builder(this)
            .setTitle(if (favorites) "علاقه‌مندی‌ها" else "تاریخچه")
            .setItems(captions) { _, index ->
                val item = items.optJSONObject(index) ?: return@setItems
                restoreHistoryItem(item)
                showLatestText(item.optString("target"))
            }
            .setNeutralButton(if (favorites) "پاک کردن علاقه‌مندی‌ها" else "پاک کردن تاریخچه") { _, _ ->
                savedPrefs.edit().remove(if (favorites) "favorites" else "history").apply()
                refreshSavedSections()
            }.show()
    }

    private fun restoreHistoryItem(item: JSONObject) {
        val source = item.optString("source")
        val target = item.optString("target")
        val sourceIsIraqi = item.optString("sourceLabel") == "عربی عراقی"
        if (sourceIsIraqi) {
            top.setText(source)
            bottom.setText(target)
            iraqiAtTop = true
            latestResultAtTop = false
            latestSourceText = source
        } else {
            top.setText(target)
            bottom.setText(source)
            iraqiAtTop = false
            latestResultAtTop = true
            latestSourceText = source
        }
        latestTranslationReady = true
        updateLabels()
    }

    private fun swapLanguages() {
        val first = top.text.toString()
        top.setText(bottom.text)
        bottom.setText(first)
        iraqiAtTop = !iraqiAtTop
        updateLabels()
        clearLatestResult()
    }

    private fun fieldActions(isTop: Boolean): LinearLayout {
        val sourceField = if (isTop) this@MainActivity.top else this@MainActivity.bottom
        return LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            val actions = listOf(
                "پخش" to {
                    val currentlyIraqi = if (isTop) iraqiAtTop else !iraqiAtTop
                    speak(sourceField.text.toString(), currentlyIraqi)
                },
                "کپی" to { copy(sourceField.text.toString()) },
                "اشتراک" to { share(sourceField.text.toString()) },
                "پاک" to {
                    sourceField.text.clear()
                    clearLatestResult()
                }
            )
            actions.forEach { (caption, action) ->
                addView(TextView(this@MainActivity).apply {
                    text = caption
                    contentDescription = "$caption برای ${if (isTop) topLabel.text else bottomLabel.text}"
                    isFocusable = true
                    textSize = 12f
                    gravity = Gravity.CENTER
                    setTextColor(teal)
                    isClickable = true
                    isFocusable = true
                    setOnClickListener { action() }
                }, LinearLayout.LayoutParams(0, -1, 1f))
            }
        }
    }

    private fun toolText(value: String, action: () -> Unit) = TextView(this).apply {
        contentDescription = if (value.contains("⇄")) "جابه‌جایی زبان‌ها" else "گزینه‌های بیشتر"
        isFocusable = true
        text = value
        textSize = 25f
        gravity = Gravity.CENTER
        setTextColor(Color.GRAY)
        setOnClickListener { action() }
    }

    private fun languageChip(value: String, action: () -> Unit) = TextView(this).apply {
        contentDescription = "ویرایش متن به زبان $value"
        isFocusable = true
        text = value
        textSize = 20f
        gravity = Gravity.CENTER
        setTextColor(Color.BLACK)
        background = rounded(Color.rgb(239, 239, 239), 22)
        setOnClickListener { action() }
    }

    private fun circle(color: Int) = android.graphics.drawable.GradientDrawable().apply {
        shape = android.graphics.drawable.GradientDrawable.OVAL
        setColor(color)
    }

    private fun rounded(color: Int, radius: Int) = android.graphics.drawable.GradientDrawable().apply {
        setColor(color)
        cornerRadius = dp(radius).toFloat()
    }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()

    private fun updateLabels() {
        topLabel.text = if (iraqiAtTop) "عربی عراقی" else "فارسی"
        bottomLabel.text = if (iraqiAtTop) "فارسی" else "عربی عراقی"
        top.hint = if (iraqiAtTop) "متن عراقی را وارد کنید…" else "متن فارسی را وارد کنید…"
        bottom.hint = if (iraqiAtTop) "متن فارسی را وارد کنید…" else "متن عراقی را وارد کنید…"
        topMic.text = if (iraqiAtTop) "🎙\nگفتار عراقی" else "🎙\nگفتار فارسی"
        topMic.contentDescription = if (iraqiAtTop) "تشخیص گفتار آفلاین عربی عراقی" else "تشخیص گفتار آفلاین فارسی"
        bottomMic.text = if (iraqiAtTop) "🎙\nگفتار فارسی" else "🎙\nگفتار عراقی"
        bottomMic.contentDescription = if (iraqiAtTop) "تشخیص گفتار آفلاین فارسی" else "تشخیص گفتار آفلاین عربی عراقی"
    }

    // Preserve the original one-argument entry point used by the UI and existing tests.
    private fun translateFrom(sourceTop: Boolean) = translateFrom(sourceTop, autoSpeak = false)

    private fun translateFrom(sourceTop: Boolean, autoSpeak: Boolean, livePreview: Boolean = false) {
        val source = if (sourceTop) top else bottom
        val target = if (sourceTop) bottom else top
        val input = source.text.toString()
        if (input.isBlank()) {
            toast("ابتدا متن را وارد کنید.")
            return
        }
        val iraqiToPersian = if (sourceTop) iraqiAtTop else !iraqiAtTop
        // NLLB is a large CPU-bound model. Running it for every partial Whisper
        // hypothesis can queue several expensive generations while the user is
        // still speaking, then make the final result wait behind stale previews.
        // Reject unknown live previews BEFORE acquiring the translation lock;
        // otherwise this early return would leave translationInProgress stuck true.
        // The final transcript still follows the normal full translation path.
        if (livePreview && OfflinePhrasebook.translateIfKnown(input, iraqiToPersian) == null) {
            target.text.clear()
            clearLatestResult()
            return
        }
        if (!translationInProgress.compareAndSet(false, true)) {
            toast("ترجمهٔ قبلی هنوز در حال انجام است.")
            return
        }
        // Remove the previous result immediately so a failed new request cannot
        // leave stale output looking like the translation of the current input.
        target.text.clear()
        clearLatestResult()
        val directionLabel = if (iraqiToPersian) "عراقی به فارسی" else "فارسی به عراقی"
        if (!livePreview) toast("در حال ترجمهٔ $directionLabel…")

        Thread {
            val result = runCatching {
                val exactPhrase = OfflinePhrasebook.translateIfKnown(input, iraqiToPersian)
                if (exactPhrase != null) {
                    exactPhrase to false
                } else {
                    val modelDirectory = nllbCandidateDirectory()
                    if (modelDirectory.isDirectory) {
                        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                        val memoryInfo = ActivityManager.MemoryInfo()
                        activityManager.getMemoryInfo(memoryInfo)
                        check(
                            NllbDeviceReadiness.isSupported(
                                isLowRamDevice = activityManager.isLowRamDevice,
                                totalMemoryBytes = memoryInfo.totalMem,
                                availableMemoryBytes = memoryInfo.availMem
                            )
                        ) {
                            "برای اجرای NLLB حداقل ۳ گیگابایت RAM کل و ۱٫۸ گیگابایت RAM آزاد لازم است. مدل روی این دستگاه بارگذاری نشد."
                        }
                        val verification = NllbCandidatePackage.verifyInstalledPackage(modelDirectory)
                        check(verification.isValid) {
                            "بستهٔ NLLB نصب‌شده معتبر نیست: ${verification.errors.joinToString()}"
                        }
                        val runtime = nllbTranslator ?: synchronized(nllbRuntimeLock) {
                            nllbTranslator ?: NllbOnnxTranslator.open(modelDirectory).also {
                                nllbTranslator = it
                            }
                        }
                        runtime.translate(input, iraqiToPersian) to true
                    } else {
                        translationEngine.translate(input, iraqiToPersian) to false
                    }
                }
            }
            runOnUiThread {
                translationInProgress.set(false)
                if (isFinishing || isDestroyed) {
                    synchronized(nllbRuntimeLock) {
                        nllbTranslator?.close()
                        nllbTranslator = null
                    }
                    return@runOnUiThread
                }
                if (livePreview && source.text.toString() != input) {
                    // A newer live hypothesis arrived while this translation was running.
                    return@runOnUiThread
                }
                result.fold(
                    onSuccess = { (translated, usedNllb) ->
                        when {
                            translated.isBlank() -> {
                                target.text.clear()
                                clearLatestResult()
                                toast("ترجمه انجام نشد: موتور ترجمه خروجی خالی برگرداند.")
                            }
                            usedNllb && TranslationOutputPolicy.isUnchanged(input, translated) -> {
                                // An echoed source is not evidence of a successful translation.
                                target.text.clear()
                                showLatestText("مدل متن ورودی را بدون تغییر برگرداند؛ ترجمه‌ای ارائه نشد.")
                                toast("مدل نتوانست متن را ترجمه کند.")
                            }
                            !usedNllb && translated == OfflinePhrasebook.UNKNOWN_TRANSLATION_MESSAGE -> {
                                // A phrasebook miss is a limitation notice, not a translation.
                                // Keep it out of the target editor and history so it cannot be
                                // mistaken for translated content.
                                target.text.clear()
                                showLatestText(translated)
                                latestSourceText = input
                                latestResultAtTop = !sourceTop
                                toast("این عبارت ترجمه نشد؛ در واژه‌نامهٔ بازبینی‌شده وجود ندارد.")
                            }
                            else -> {
                                target.setText(translated)
                                latestTranslationReady = true
                                if (!livePreview) {
                                    saveHistory(
                                        if (iraqiToPersian) "عربی عراقی" else "فارسی",
                                        input,
                                        if (iraqiToPersian) "فارسی" else "عربی عراقی",
                                        translated
                                    )
                                }
                                (getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager)
                                    .hideSoftInputFromWindow(source.windowToken, 0)
                                showLatestText(translated)
                                latestSourceText = input
                                latestResultAtTop = !sourceTop
                                if (!livePreview) {
                                    toast(if (usedNllb) "خروجی آزمایشی NLLB؛ لهجهٔ عراقی تأیید نشده است." else "ترجمه با واژه‌نامهٔ بازبینی‌شده انجام شد.")
                                }
                                // For microphone input, speak only after a real translation
                                // has been placed in the target field. Never read a failure
                                // notice or unchanged source text as if it were a translation.
                                if (autoSpeak && !livePreview) speak(translated, isIraqi = !iraqiToPersian)
                            }
                        }
                    },
                    onFailure = { error ->
                        if (!livePreview) toast("ترجمه انجام نشد: ${error.message ?: "خطای ناشناخته"}")
                    }
                )
            }
        }.start()
    }

    private fun saveHistory(sourceLabel: String, source: String, targetLabel: String, target: String) {
        val existing = readItems("history")
        val updated = JSONArray()
        val item = JSONObject().put("sourceLabel", sourceLabel).put("source", source)
            .put("targetLabel", targetLabel).put("target", target)

        // Add the newest translation first, then retain older distinct entries.
        // JSONArray.put(0, item) replaces index 0 rather than inserting, which
        // would silently discard the previous newest history item.
        updated.put(item)
        for (index in 0 until existing.length()) {
            val previous = existing.optJSONObject(index) ?: continue
            val isSameTranslation =
                previous.optString("sourceLabel") == sourceLabel &&
                previous.optString("source") == source &&
                previous.optString("targetLabel") == targetLabel &&
                previous.optString("target") == target
            if (!isSameTranslation && updated.length() < 30) updated.put(previous)
        }
        savedPrefs.edit().putString("history", updated.toString()).apply()
        refreshSavedSections()
    }

    private fun saveFavorite() {
        // Preserve the exact editor contents so the stale-result check
        // compares like-for-like, including intentional surrounding whitespace.
        val topText = top.text.toString()
        val bottomText = bottom.text.toString()
        if (topText.isBlank() || bottomText.isBlank()) {
            toast("برای ذخیره، هر دو کادر باید متن داشته باشند.")
            return
        }

        // A favorite must represent the exact latest translation, not text
        // edited in either field after that translation was produced.
        val sourceIsTop = !latestResultAtTop
        val source = if (sourceIsTop) topText else bottomText
        val target = if (sourceIsTop) bottomText else topText
        if (latestSourceText.isBlank() || source != latestSourceText || target != latestResultText) {
            toast("متن تغییر کرده است؛ ابتدا دوباره ترجمه کنید، سپس ذخیره کنید.")
            return
        }
        val sourceLabel = if (sourceIsTop) topLabel.text.toString() else bottomLabel.text.toString()
        val targetLabel = if (sourceIsTop) bottomLabel.text.toString() else topLabel.text.toString()

        val items = readItems("favorites")
        val item = JSONObject().put("sourceLabel", sourceLabel).put("source", source)
            .put("targetLabel", targetLabel).put("target", target)
        val duplicate = (0 until items.length()).any {
            val old = items.optJSONObject(it)
            old != null &&
                old.optString("sourceLabel") == sourceLabel &&
                old.optString("source") == source &&
                old.optString("targetLabel") == targetLabel &&
                old.optString("target") == target
        }
        if (!duplicate) {
            items.put(item)
            // Keep the newest 100 favorites so repeated use cannot grow the
            // preferences file without a bound. Existing order is oldest first.
            val bounded = JSONArray()
            val firstRetained = (items.length() - 100).coerceAtLeast(0)
            for (index in firstRetained until items.length()) {
                items.optJSONObject(index)?.let { bounded.put(it) }
            }
            savedPrefs.edit().putString("favorites", bounded.toString()).apply()
        }
        refreshSavedSections()
        toast(if (duplicate) "این ترجمه از قبل ذخیره شده است." else "به علاقه‌مندی‌ها اضافه شد.")
    }

    private fun readItems(key: String): JSONArray = try {
        JSONArray(savedPrefs.getString(key, "[]") ?: "[]")
    } catch (_: Exception) { JSONArray() }

    private fun refreshSavedSections() {
        if (!::historyContainer.isInitialized || !::favoritesContainer.isInitialized) return
        renderSavedItems(historyContainer, readItems("history"), false)
        renderSavedItems(favoritesContainer, readItems("favorites"), true)
    }

    private fun renderSavedItems(container: LinearLayout, items: JSONArray, favorites: Boolean) {
        container.removeAllViews()
        if (items.length() == 0) {
            container.addView(TextView(this).apply {
                text = if (favorites) "هنوز مورد علاقه‌ای ذخیره نشده است." else "هنوز ترجمه‌ای ثبت نشده است."
                textSize = 13f
                setTextColor(Color.DKGRAY)
                setPadding(4, 4, 4, 10)
            })
            return
        }
        for (index in 0 until items.length()) {
            val item = items.optJSONObject(index) ?: continue
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(4, 5, 4, 5)
            }
            val content = TextView(this).apply {
                text = "${item.optString("sourceLabel")}: ${item.optString("source")}\n${item.optString("targetLabel")}: ${item.optString("target")}"
                textSize = 14f
                setTextColor(Color.DKGRAY)
                setPadding(6, 4, 6, 4)
                setOnClickListener {
                    restoreHistoryItem(item)
                    showLatestText(item.optString("target"))
                }
            }
            row.addView(content, LinearLayout.LayoutParams(0, -2, 1f))
            if (favorites) row.addView(button("حذف") {
                val updated = readItems("favorites")
                updated.remove(index)
                savedPrefs.edit().putString("favorites", updated.toString()).apply()
                refreshSavedSections()
            })
            container.addView(row, full())
            container.addView(View(this).apply { setBackgroundColor(Color.LTGRAY) },
                LinearLayout.LayoutParams(-1, 1))
        }
    }

    /**
     * Imports a user-selected SMaLL-100 folder into app-private candidate storage.
     * The candidate is structurally checked but is not activated for translation.
     */
    private fun showModelPackageStatus() {
        val nllbDirectory = nllbCandidateDirectory()
        val nllbStatus = ModelPackageStatusInspector.inspect(
            nllbDirectory,
            NllbCandidatePackage.files
        )
        val nllbSummary = if (nllbStatus.integrityVerified) {
            "\n\nبستهٔ NLLB روی گوشی نصب و هش‌های هر شش فایل تأیید شده است."
        } else {
            "\n\nبستهٔ NLLB هنوز نصب نشده است."
        }
        AlertDialog.Builder(this)
            .setTitle("موتور ترجمهٔ آفلاین")
            .setMessage(
                "مدل هدف: NLLB-200 distilled 600M با پشتیبانی کدهای acm_Arab و pes_Arab. حجم بسته ۶۵۸ مگابایت (حدود ۶۲۸ MiB) است. استفاده فقط شخصی و غیرتجاری؛ مجوز CC BY-NC 4.0 و ذکر منبع Meta AI لازم است.\n\n" +
                    "برای نصب آفلاین، پوشهٔ حاوی فایل‌های encoder.onnx، encoder.bin، decoder.onnx، decoder.bin، shared.bin و tokenizer.json را انتخاب کن. برنامه آن‌ها را در حافظهٔ خصوصی کپی و SHA-256 پین‌شده را بررسی می‌کند.\n\n" +
                    "اجرای فنی NLLB روی Android Emulator در هر دو جهت ثبت شده است؛ اما کیفیت ترجمهٔ عراقی تأیید نشده و آزمون روی گوشی فیزیکی هنوز انجام نشده است. نصب فایل‌ها به‌تنهایی تضمین‌کنندهٔ ترجمهٔ درست نیست." +
                    nllbSummary
            )
            .setPositiveButton("نصب بستهٔ NLLB") { _, _ -> launchNllbFolderPicker() }
            .setNegativeButton("بستن", null)
            .show()
    }

    private fun nllbCandidateDirectory(): File =
        File(File(filesDir, "model-candidates"), NllbCandidatePackage.PACKAGE_ID)

    private fun launchNllbFolderPicker() {
        importingNllbPackage = true
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, modelPackagePickerRequest)
        } catch (_: Exception) {
            importingNllbPackage = false
            toast("انتخاب‌گر پوشه در این دستگاه در دسترس نیست.")
        }
    }

    private fun small100CandidateDirectory(): File =
        File(File(filesDir, "model-candidates"), "small100-${Small100ModelPackage.REVISION}")

    private fun launchSmall100FolderPicker() {
        val intent = Intent(Intent.ACTION_OPEN_DOCUMENT_TREE).apply {
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION)
        }
        try {
            startActivityForResult(intent, modelPackagePickerRequest)
        } catch (_: Exception) {
            toast("انتخاب‌گر پوشه در این دستگاه در دسترس نیست.")
        }
    }

    @Deprecated("Uses the platform folder picker for compatibility with the current minimum SDK")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode != modelPackagePickerRequest) return
        if (resultCode != RESULT_OK) {
            importingNllbPackage = false
            return
        }
        val treeUri = data?.data ?: run {
            importingNllbPackage = false
            return
        }
        try {
            val flags = data.flags and (Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION)
            contentResolver.takePersistableUriPermission(treeUri, flags and Intent.FLAG_GRANT_READ_URI_PERMISSION)
        } catch (_: Exception) {
            // Some document providers grant only transient access; this import uses
            // the URI immediately and does not rely on a persisted permission.
        }
        if (importingNllbPackage) {
            importingNllbPackage = false
            importNllbFromTree(treeUri)
        } else {
            importSmall100FromTree(treeUri)
        }
    }

    private fun importSmall100FromTree(treeUri: Uri) {
        val cancelled = AtomicBoolean(false)
        modelDiscoveryCancelled = cancelled
        val discovery = ProgressDialog(this).apply {
            setTitle("بررسی پوشهٔ مدل")
            setMessage("در حال یافتن چهار فایل لازم…")
            setCancelable(true)
            setButton(ProgressDialog.BUTTON_NEGATIVE, "لغو") { _, _ -> cancelled.set(true) }
            setOnCancelListener { cancelled.set(true) }
            show()
        }
        Thread {
            val discoveryResult = runCatching {
                findSmall100Documents(treeUri) { cancelled.get() }
            }
            runOnUiThread {
                if (modelDiscoveryCancelled === cancelled) modelDiscoveryCancelled = null
                if (isFinishing || isDestroyed) {
                    if (discovery.isShowing) discovery.dismiss()
                    return@runOnUiThread
                }
                if (discovery.isShowing) discovery.dismiss()
                if (cancelled.get()) {
                    toast("جست‌وجوی پوشه لغو شد.")
                    return@runOnUiThread
                }
                val found = discoveryResult.getOrElse { error ->
                    toast("خواندن پوشه ناموفق بود: ${error.message ?: "خطای ناشناخته"}")
                    return@runOnUiThread
                }
                val missing = Small100ModelPackage.requiredFiles - found.keys
                if (missing.isNotEmpty()) {
                    toast("فایل‌های لازم پیدا نشدند: ${missing.joinToString()}")
                    return@runOnUiThread
                }
                importSmall100Files(found)
            }
        }.start()
    }

    private fun importSmall100Files(found: Map<String, Uri>) {
        val cancelled = AtomicBoolean(false)
        modelImportCancelled = cancelled
        val progress = ProgressDialog(this).apply {
            setTitle("واردکردن مدل نامزد")
            setMessage("آماده‌سازی فایل‌ها…")
            setProgressStyle(ProgressDialog.STYLE_HORIZONTAL)
            max = Small100ModelPackage.requiredFiles.size
            progress = 0
            setCancelable(false)
            setButton(ProgressDialog.BUTTON_NEGATIVE, "لغو") { _, _ -> cancelled.set(true) }
            show()
        }

        Thread {
            val result = Small100ModelPackageImporter.importCandidate(
                small100CandidateDirectory(),
                openFile = { name -> found[name]?.let(contentResolver::openInputStream) },
                isCancelled = { cancelled.get() },
                onProgress = { completed, _, name ->
                    runOnUiThread {
                        if (!cancelled.get()) {
                            progress.progress = completed
                            progress.setMessage("بررسی و کپی: $name")
                        }
                    }
                }
            )
            runOnUiThread {
                if (modelImportCancelled === cancelled) modelImportCancelled = null
                if (isFinishing || isDestroyed) {
                    if (progress.isShowing) progress.dismiss()
                    return@runOnUiThread
                }
                if (progress.isShowing) progress.dismiss()
                if (result.imported) {
                    AlertDialog.Builder(this)
                        .setTitle("بستهٔ نامزد ذخیره شد")
                        .setMessage(
                            "چهار فایل در حافظهٔ خصوصی برنامه کپی شدند و SHA-256 آن‌ها با مقادیر پین‌شدهٔ نسخهٔ رسمی مدل تطبیق داده شد.\n\n" +
                                "این فقط سلامت و اصالت فایل‌های بسته را تأیید می‌کند؛ اجرای ONNX روی Android و کیفیت ترجمه هنوز تأیید نشده‌اند، بنابراین مدل برای ترجمه فعال نشده است."
                        )
                        .setPositiveButton("باشه", null)
                        .show()
                } else {
                    val message = result.errors.joinToString("\n")
                    toast(if (result.cancelled) "واردکردن لغو شد." else "واردکردن ناموفق بود: $message")
                }
            }
        }.start()
    }

    private fun importNllbFromTree(treeUri: Uri) {
        val cancelled = AtomicBoolean(false)
        modelDiscoveryCancelled = cancelled
        val progress = ProgressDialog(this).apply {
            setTitle("نصب مدل NLLB")
            setMessage("در حال پیدا کردن شش فایل مدل…")
            setCancelable(true)
            setButton(ProgressDialog.BUTTON_NEGATIVE, "لغو") { _, _ -> cancelled.set(true) }
            setOnCancelListener { cancelled.set(true) }
            show()
        }
        Thread {
            val result = runCatching { findNllbDocuments(treeUri, cancelled::get) }
            runOnUiThread {
                if (modelDiscoveryCancelled === cancelled) modelDiscoveryCancelled = null
                if (isFinishing || isDestroyed) {
                    if (progress.isShowing) progress.dismiss()
                    return@runOnUiThread
                }
                if (progress.isShowing) progress.dismiss()
                if (cancelled.get()) {
                    toast("نصب لغو شد.")
                    return@runOnUiThread
                }
                val found = result.getOrElse {
                    toast("خواندن پوشه ناموفق بود: ${it.message ?: "خطای ناشناخته"}")
                    return@runOnUiThread
                }
                val missing = NllbCandidatePackage.files.map { it.fileName }.toSet() - found.keys
                if (missing.isNotEmpty()) {
                    toast("فایل‌های لازم پیدا نشدند: ${missing.joinToString()}")
                    return@runOnUiThread
                }
                installNllbFiles(found)
            }
        }.start()
    }

    private fun findNllbDocuments(treeUri: Uri, isCancelled: () -> Boolean): Map<String, Uri> {
        val expected = NllbCandidatePackage.files.map { it.fileName }.toSet()
        val found = linkedMapOf<String, Uri>()
        val queue = ArrayDeque<Pair<String, Int>>()
        queue.add(DocumentsContract.getTreeDocumentId(treeUri) to 0)
        val visited = mutableSetOf<String>()
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        while (queue.isNotEmpty() && found.size < expected.size) {
            if (isCancelled()) return found
            val (parentId, depth) = queue.removeFirst()
            if (!visited.add(parentId) || depth > 4) continue
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            val cursor = contentResolver.query(children, columns, null, null, null) ?: continue
            cursor.use {
                val idColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val typeColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (it.moveToNext()) {
                    if (isCancelled()) return found
                    val id = it.getString(idColumn) ?: continue
                    val name = it.getString(nameColumn) ?: continue
                    val type = it.getString(typeColumn)
                    if (name in expected) {
                        found[name] = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                    } else if (type == DocumentsContract.Document.MIME_TYPE_DIR && depth < 4) {
                        queue.add(id to depth + 1)
                    }
                }
            }
        }
        return found
    }

    private fun installNllbFiles(found: Map<String, Uri>) {
        val cancelled = AtomicBoolean(false)
        modelImportCancelled = cancelled
        val progress = ProgressDialog(this).apply {
            setTitle("نصب مدل NLLB")
            setMessage("آماده‌سازی فایل‌ها…")
            setProgressStyle(ProgressDialog.STYLE_HORIZONTAL)
            max = NllbCandidatePackage.files.size
            progress = 0
            setCancelable(false)
            setButton(ProgressDialog.BUTTON_NEGATIVE, "لغو") { _, _ -> cancelled.set(true) }
            show()
        }
        Thread {
            val result = ModelPackageStager.install(
                nllbCandidateDirectory(),
                NllbCandidatePackage.files,
                openFile = { name -> found[name]?.let(contentResolver::openInputStream) },
                isCancelled = { cancelled.get() },
                onFileCopied = { completed, _, name ->
                    runOnUiThread {
                        if (!cancelled.get()) {
                            progress.progress = completed
                            progress.setMessage("کپی و بررسی: $name")
                        }
                    }
                }
            )
            runOnUiThread {
                if (modelImportCancelled === cancelled) modelImportCancelled = null
                if (isFinishing || isDestroyed) {
                    if (progress.isShowing) progress.dismiss()
                    return@runOnUiThread
                }
                if (progress.isShowing) progress.dismiss()
                if (result.installed) {
                    toast("بستهٔ NLLB با موفقیت نصب و هش‌های فایل‌ها تأیید شد؛ اجرای ترجمه هنوز آزمایش نشده است.")
                } else {
                    toast(if (result.cancelled) "نصب لغو شد." else "نصب ناموفق بود: ${result.verification.errors.joinToString()}")
                }
            }
        }.start()
    }

    private fun findSmall100Documents(treeUri: Uri, isCancelled: () -> Boolean): Map<String, Uri> {
        val found = linkedMapOf<String, Uri>()
        val queue = ArrayDeque<Triple<String, Int, String>>()
        queue.add(Triple(DocumentsContract.getTreeDocumentId(treeUri), 0, ""))
        val visited = mutableSetOf<String>()
        val columns = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE
        )
        while (queue.isNotEmpty() && found.size < Small100ModelPackage.requiredFiles.size) {
            if (isCancelled()) return found
            val (parentId, depth, parentPath) = queue.removeFirst()
            if (!visited.add(parentId) || depth > 4) continue
            val children = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            val cursor: Cursor = contentResolver.query(children, columns, null, null, null) ?: continue
            cursor.use {
                val idColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val typeColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                while (it.moveToNext()) {
                    if (isCancelled()) return found
                    val id = it.getString(idColumn) ?: continue
                    val name = it.getString(nameColumn) ?: continue
                    val type = it.getString(typeColumn)
                    val relativePath = if (parentPath.isEmpty()) name else "$parentPath/$name"
                    if (name in Small100ModelPackage.requiredFiles &&
                        Small100ModelPackage.isExpectedUpstreamPath(name, relativePath)
                    ) {
                        found[name] = DocumentsContract.buildDocumentUriUsingTree(treeUri, id)
                    } else if (type == DocumentsContract.Document.MIME_TYPE_DIR && depth < 4) {
                        queue.add(Triple(id, depth + 1, relativePath))
                    }
                }
            }
        }
        return found
    }

    private fun listen(forTop: Boolean) {
        if (offlineSpeech.isBusy) {
            when {
                offlineSpeech.isRecording -> {
                    offlineSpeech.stop()
                    toast("شنیدن متوقف شد؛ متن نهایی و ترجمه در حال تکمیل است…")
                }
                offlineSpeech.isCapturePending -> {
                    offlineSpeech.stop()
                    toast("آماده‌سازی ضبط لغو شد.")
                }
                else -> toast("در حال تکمیل متن و ترجمهٔ نهایی هستم؛ کمی صبر کن.")
            }
            return
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            pendingSpeechTop = forTop
            requestPermissions(arrayOf(Manifest.permission.RECORD_AUDIO), SPEECH_PERMISSION_REQUEST)
            return
        }
        val isIraqi = if (forTop) iraqiAtTop else !iraqiAtTop
        val modelNeedsLoading = !offlineSpeech.isModelLoaded
        activeSpeechTop = forTop
        offlineSpeech.start(forTop, isIraqi)
        if (modelNeedsLoading) toast("مدل گفتار آفلاین در حال آماده‌شدن است؛ پس از ظاهرشدن پیام «در حال شنیدن» صحبت کن.")
        else toast("در حال شنیدن؛ متن و ترجمه هنگام صحبت به‌روز می‌شوند. برای توقف دوباره میکروفون را لمس کن.")
    }

    private fun updateMicState(recording: Boolean) {
        if (!::topMic.isInitialized || !::bottomMic.isInitialized) return
        val target = activeSpeechTop
        if (recording && target != null) {
            val source = if (target) top else bottom
            source.text.clear()
            clearLatestResult()
            val mic = if (target) topMic else bottomMic
            mic.text = "🔴\nدر حال ضبط\nبرای پایان لمس کن"
            mic.alpha = 0.75f
            mic.contentDescription = "در حال تشخیص زندهٔ گفتار آفلاین؛ برای توقف دوباره لمس کنید"
        } else if (!recording) {
            topMic.alpha = 1f
            bottomMic.alpha = 1f
            activeSpeechTop = null
            updateLabels()
        }
    }

    override fun onRequestPermissionsResult(
        requestCode: Int, permissions: Array<out String>, grantResults: IntArray
    ) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults)
        if (requestCode == SPEECH_PERMISSION_REQUEST) {
            val target = pendingSpeechTop
            pendingSpeechTop = null
            if (grantResults.firstOrNull() == PackageManager.PERMISSION_GRANTED && target != null) {
                listen(target)
            } else {
                toast("برای استفاده از میکروفون باید مجوز ضبط صدا را بدهی؛ صدا فقط روی همین گوشی پردازش می‌شود.")
            }
        }
    }

    /** System TTS may download or stream voices; offline playback is not certified. */
    private fun speak(text: String, isIraqi: Boolean) {
        if (text.isBlank()) {
            toast("متنی برای پخش وجود ندارد.")
            return
        }
        val localeTag = if (isIraqi) "ar-IQ" else "fa-IR"
        val current = textToSpeech
        if (current == null) {
            pendingSpeech = text to localeTag
            textToSpeech = runCatching {
                TextToSpeech(this) { status ->
                    if (isDestroyed) {
                        textToSpeech?.shutdown()
                        textToSpeech = null
                        return@TextToSpeech
                    }
                    if (status != TextToSpeech.SUCCESS) {
                        pendingSpeech = null
                        toast("موتور گفتار دستگاه آماده نشد.")
                    } else {
                        textToSpeechReady = true
                        val pending = pendingSpeech
                        pendingSpeech = null
                        if (pending != null) speakWithOfflineVoice(pending.first, pending.second)
                    }
                }
            }.getOrElse {
                pendingSpeech = null
                toast("موتور گفتار آفلاین در دستگاه در دسترس نیست.")
                null
            }
            if (textToSpeech != null) toast("در حال بررسی صدای آفلاین دستگاه…")
            return
        }
        if (!textToSpeechReady) {
            pendingSpeech = text to localeTag
            toast("موتور گفتار هنوز آماده نشده است.")
            return
        }
        speakWithOfflineVoice(text, localeTag)
    }

    private fun speakWithOfflineVoice(text: String, localeTag: String) {
        val engine = textToSpeech ?: return
        val availableVoices = engine.voices?.toList().orEmpty()
        val selectedVoiceIndex = SpeechLocaleSupport.selectOfflineVoiceIndex(
            localeTag,
            availableVoices.map { voice ->
                SpeechVoiceDescriptor(
                    localeTag = voice.locale.toLanguageTag(),
                    requiresNetwork = voice.isNetworkConnectionRequired
                )
            }
        )
        val voice = selectedVoiceIndex?.let(availableVoices::getOrNull)
        if (voice == null) {
            val languageName = if (localeTag == "ar-IQ") "عربی" else "فارسی"
            toast("هیچ صدای آفلاین سازگار برای $languageName روی دستگاه نصب نیست؛ اینترنت استفاده نمی‌شود.")
            return
        }
        if (!SpeechLocaleSupport.containsExactLocale(localeTag, listOf(voice.locale.toLanguageTag()))) {
            val spokenLanguage = if (localeTag == "ar-IQ") "عربی عمومی/منطقه‌ای" else "فارسی با گونهٔ منطقه‌ای دیگر"
            toast("صدای دقیق منطقه‌ای موجود نیست؛ از $spokenLanguage آفلاین استفاده می‌شود.")
        }
        if (engine.setVoice(voice) != TextToSpeech.SUCCESS) {
            toast("صدای آفلاین انتخاب‌شده فعال نشد.")
            return
        }
        val result = engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "offline-$localeTag")
        if (result == TextToSpeech.ERROR) toast("پخش گفتار شروع نشد.")
    }

    private fun latestTranslationText(): String {
        if (!latestTranslationReady) return ""
        return (if (latestResultAtTop) top else bottom).text.toString()
    }

    private fun copyLatestTranslation() {
        val translated = latestTranslationText()
        if (translated.isBlank()) {
            toast("ترجمه‌ای برای کپی وجود ندارد.")
            return
        }
        copy(translated)
    }

    private fun shareLatestTranslation() {
        val translated = latestTranslationText()
        if (translated.isBlank()) {
            toast("ترجمه‌ای برای اشتراک‌گذاری وجود ندارد.")
            return
        }
        share(translated)
    }

    private fun copy(text: String) {
        if (text.isBlank()) return
        (getSystemService(CLIPBOARD_SERVICE) as ClipboardManager)
            .setPrimaryClip(ClipData.newPlainText("ترجمه", text))
        toast("متن کپی شد.")
    }

    private fun share(text: String) {
        if (text.isBlank()) return
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        startActivity(Intent.createChooser(send, "اشتراک‌گذاری متن"))
    }

    private fun shareBoth() {
        if (top.text.isBlank() && bottom.text.isBlank()) return
        share("${topLabel.text}:\n${top.text}\n\n${bottomLabel.text}:\n${bottom.text}")
    }

    private fun label(value: String) = TextView(this).apply {
        text = value
        textSize = 17f
        typeface = Typeface.DEFAULT_BOLD
        setTextColor(teal)
        setPadding(2, 12, 2, 8)
    }

    private fun editor(hintText: String) = EditText(this).apply {
        hint = hintText
        textSize = 18f
        minLines = 4
        gravity = Gravity.TOP or Gravity.RIGHT
        setTextColor(Color.rgb(25, 35, 35))
        setPadding(14, 14, 14, 14)
        setBackgroundColor(Color.WHITE)
        textDirection = View.TEXT_DIRECTION_FIRST_STRONG
    }

    private fun button(caption: String, action: () -> Unit) = Button(this).apply {
        text = caption
        textSize = 11f
        setTextColor(Color.WHITE)
        setBackgroundColor(teal)
        setOnClickListener { action() }
    }

    private fun actionRow(vararg buttons: Button) = LinearLayout(this).apply {
        orientation = LinearLayout.HORIZONTAL
        buttons.forEach { addView(it, LinearLayout.LayoutParams(0, -2, 1f).apply { marginEnd = 3 }) }
    }

    private fun full(height: Int = -2) = LinearLayout.LayoutParams(-1, height).apply { bottomMargin = 7 }
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putString(STATE_TOP, top.text.toString())
        outState.putString(STATE_BOTTOM, bottom.text.toString())
        outState.putBoolean(STATE_IRAQI_AT_TOP, iraqiAtTop)
        outState.putString(STATE_LATEST_RESULT, latestResultText)
        outState.putBoolean(STATE_LATEST_RESULT_TOP, latestResultAtTop)
        outState.putString(STATE_LATEST_SOURCE, latestSourceText)
        super.onSaveInstanceState(outState)
    }

    override fun onDestroy() {
        modelDiscoveryCancelled?.set(true)
        modelImportCancelled?.set(true)
        pendingSpeech = null
        if (::offlineSpeech.isInitialized) offlineSpeech.close()
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        textToSpeech = null
        textToSpeechReady = false
        // Do not close native ONNX sessions while a background translation may
        // still be using them. Its completion callback releases them if this
        // Activity has already been destroyed.
        if (!translationInProgress.get()) {
            synchronized(nllbRuntimeLock) {
                nllbTranslator?.close()
                nllbTranslator = null
            }
        }
        super.onDestroy()
    }
}
