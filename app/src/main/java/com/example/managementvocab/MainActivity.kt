
package com.example.managementvocab

import android.app.Activity
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.widget.*
import android.content.Context
import android.content.res.ColorStateList
import android.speech.tts.TextToSpeech
import java.util.Locale
import org.json.JSONArray
import com.google.android.material.button.MaterialButton
import com.google.android.material.card.MaterialCardView
import com.google.android.material.progressindicator.LinearProgressIndicator
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Word(val en: String, val fa: String, val category: String)

class MainActivity : Activity(), TextToSpeech.OnInitListener {

    private var textToSpeech: TextToSpeech? = null
    private var ttsReady = false
    private val words = WordBank.words

    private val prefs by lazy {
        getSharedPreferences("study", Context.MODE_PRIVATE)
    }

    private var lesson = 0
    private var todayWords = listOf<Word>()
    private var index = 0
    private var revealed = false

    private lateinit var root: LinearLayout
    private lateinit var cardText: TextView
    private lateinit var speakButton: MaterialButton
    private lateinit var progress: TextView
    private lateinit var progressBar: LinearProgressIndicator
    private lateinit var categoryLabel: TextView
    private lateinit var reveal: MaterialButton
    private lateinit var answerRow: LinearLayout
    private lateinit var lessonNav: LinearLayout
    private lateinit var previousButton: MaterialButton
    private lateinit var nextButton: MaterialButton

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun todayLesson(): Int {
        return ChronoUnit.DAYS.between(
            LocalDate.of(2026, 1, 1),
            LocalDate.now()
        ).toInt().coerceAtLeast(0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        textToSpeech = TextToSpeech(this, this)

        val savedLesson = prefs.getInt("current_lesson", 0)
        lesson = maxOf(savedLesson, todayLesson())

        // سازگاری با اطلاعات نسخه قبلی برنامه
        migrateOldData()

        prefs.edit().putInt("current_lesson", lesson).apply()

        loadLesson()
        showScreen()
    }

    private fun migrateOldData() {
        val today = LocalDate.now().toString()
        val oldDate = prefs.getString("date", "") ?: ""

        val currentKey = "lesson_${lesson}_words"

        if (!prefs.contains(currentKey) && oldDate == today) {
            val oldWords = JSONArray(
                prefs.getString("today", "[]")
            )

            if (oldWords.length() > 0) {
                prefs.edit().putString(
                    currentKey,
                    oldWords.toString()
                ).putInt(
                    "lesson_${lesson}_done",
                    prefs.getInt("done", 0)
                ).apply()
            }

            val oldWrong = JSONArray(
                prefs.getString("wrong", "[]")
            )

            if (oldWrong.length() > 0) {
                val nextKey = "lesson_${lesson + 1}_due"
                val existing = JSONArray(
                    prefs.getString(nextKey, "[]")
                )

                val ids = mutableSetOf<Int>()

                for (i in 0 until existing.length()) {
                    ids.add(existing.optInt(i, -1))
                }

                for (i in 0 until oldWrong.length()) {
                    val id = oldWrong.optInt(i, -1)
                    if (id in words.indices) ids.add(id)
                }

                prefs.edit().putString(
                    nextKey,
                    JSONArray(ids.toList()).toString()
                ).apply()
            }
        }
    }

    private fun loadLesson() {
        val key = "lesson_${lesson}_words"

        if (!prefs.contains(key)) {
            createLesson(lesson)
        }

        val arr = JSONArray(prefs.getString(key, "[]"))

        todayWords = (0 until arr.length()).mapNotNull {
            val id = arr.optInt(it, -1)
            if (id in words.indices) words[id] else null
        }

        index = prefs.getInt(
            "lesson_${lesson}_done", 0
        ).coerceIn(0, todayWords.size)

        revealed = false
    }

    private fun createLesson(number: Int) {
        val dueKey = "lesson_${number}_due"
        val due = JSONArray(
            prefs.getString(dueKey, "[]")
        )

        val chosenIds = mutableListOf<Int>()

        // ابتدا واژه‌های اشتباه درس قبل
        for (i in 0 until due.length()) {
            val id = due.optInt(i, -1)
            if (id in words.indices && id !in chosenIds) {
                chosenIds.add(id)
            }
        }

        // سپس واژه‌های جدید
        var cursor = (number * 7) % words.size

        while (chosenIds.size < 7 && chosenIds.size < words.size) {
            if (cursor !in chosenIds) {
                chosenIds.add(cursor)
            }
            cursor = (cursor + 1) % words.size
        }

        prefs.edit()
            .putString(
                "lesson_${number}_words",
                JSONArray(chosenIds).toString()
            )
            .putInt("lesson_${number}_done", 0)
            .apply()
    }

    private fun showScreen() {
        window.statusBarColor = Color.rgb(248, 247, 255)
        window.navigationBarColor = Color.rgb(248, 247, 255)

        window.decorView.systemUiVisibility =
            View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
            View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(28), dp(22), dp(24))
            setBackgroundColor(Color.rgb(248, 247, 255))
        }

        val header = TextView(this).apply {
            text = "ManageLeX"
            textSize = 14f
            letterSpacing = 0.08f
            setTextColor(Color.rgb(103, 80, 164))
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = "واژگان تخصصی مدیریت"
            textSize = 25f
            setTextColor(Color.rgb(29, 27, 32))
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }

        progress = TextView(this).apply {
            textSize = 14f
            setTextColor(Color.rgb(73, 69, 79))
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(12))
        }

        progressBar = LinearProgressIndicator(this).apply {
            trackThickness = dp(7)
            trackCornerRadius = dp(8)
            setIndicatorColor(Color.rgb(103, 80, 164))
            trackColor = Color.rgb(230, 224, 240)
            max = 7
            progress = 0
        }

        lessonNav = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }

        previousButton = MaterialButton(this).apply {
            text = "درس قبلی"
            isAllCaps = false
            cornerRadius = dp(16)
            setOnClickListener {
                if (lesson > 0) {
                    lesson--
                    openLesson()
                }
            }
        }

        nextButton = MaterialButton(this).apply {
            text = "درس بعدی"
            isAllCaps = false
            cornerRadius = dp(16)
            backgroundTintList =
                ColorStateList.valueOf(Color.rgb(103, 80, 164))
            setTextColor(Color.WHITE)
            setOnClickListener {
                lesson++
                openLesson()
            }
        }

        lessonNav.addView(
            previousButton,
            LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginEnd = dp(6)
            }
        )

        lessonNav.addView(
            nextButton,
            LinearLayout.LayoutParams(0, dp(48), 1f).apply {
                marginStart = dp(6)
            }
        )

        categoryLabel = TextView(this).apply {
            textSize = 12f
            setTextColor(Color.rgb(73, 69, 79))
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(7), dp(14), dp(7))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(30).toFloat()
                setColor(Color.rgb(240, 235, 248))
            }
        }

        cardText = TextView(this).apply {
            textSize = 30f
            setTextColor(Color.rgb(29, 27, 32))
            gravity = Gravity.CENTER
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            setPadding(dp(16), dp(20), dp(16), dp(20))
            textAlignment = View.TEXT_ALIGNMENT_CENTER
        }

        val cardContent = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(20), dp(24), dp(20), dp(20))

            addView(
                categoryLabel,
                LinearLayout.LayoutParams(-2, -2).apply {
                    gravity = Gravity.CENTER
                    bottomMargin = dp(18)
                }
            )

            addView(cardText, LinearLayout.LayoutParams(-1, -2))
        }

        val card = MaterialCardView(this).apply {
            radius = dp(28).toFloat()
            cardElevation = dp(2).toFloat()
            strokeWidth = dp(1)
            strokeColor = Color.rgb(232, 226, 240)
            setCardBackgroundColor(Color.WHITE)
            isClickable = false
            addView(cardContent)
        }

        speakButton = MaterialButton(this).apply {
            text = "شنیدن تلفظ آمریکایی"
            isAllCaps = false
            textSize = 14f
            cornerRadius = dp(18)
            setTextColor(Color.rgb(73, 69, 79))
            backgroundTintList = ColorStateList.valueOf(Color.WHITE)
            strokeWidth = dp(1)
            strokeColor = ColorStateList.valueOf(Color.rgb(202, 196, 208))
            isEnabled = ttsReady

            setOnClickListener {
                todayWords.getOrNull(index)?.let {
                    textToSpeech?.speak(
                        it.en,
                        TextToSpeech.QUEUE_FLUSH,
                        null,
                        "managelex_word"
                    )
                }
            }
        }

        reveal = MaterialButton(this).apply {
            text = "نمایش معنی"
            isAllCaps = false
            textSize = 15f
            cornerRadius = dp(18)
            backgroundTintList =
                ColorStateList.valueOf(Color.rgb(103, 80, 164))
            setTextColor(Color.WHITE)
        }

        answerRow = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }

        root.addView(header, LinearLayout.LayoutParams(-1, -2))
        root.addView(title, LinearLayout.LayoutParams(-1, -2))
        root.addView(progress, LinearLayout.LayoutParams(-1, -2))

        root.addView(
            progressBar,
            LinearLayout.LayoutParams(-1, dp(7)).apply {
                bottomMargin = dp(16)
            }
        )

        root.addView(
            lessonNav,
            LinearLayout.LayoutParams(-1, dp(48)).apply {
                bottomMargin = dp(18)
            }
        )

        root.addView(
            card,
            LinearLayout.LayoutParams(-1, -2).apply {
                bottomMargin = dp(14)
            }
        )

        root.addView(
            speakButton,
            LinearLayout.LayoutParams(-1, dp(52)).apply {
                bottomMargin = dp(10)
            }
        )

        root.addView(
            reveal,
            LinearLayout.LayoutParams(-1, dp(54)).apply {
                bottomMargin = dp(12)
            }
        )

        root.addView(answerRow, LinearLayout.LayoutParams(-1, -2))

        setContentView(ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(root)
        })

        renderCard()
    }

    private fun openLesson() {
        prefs.edit().putInt("current_lesson", lesson).apply()
        loadLesson()
        renderCard()
    }

    private fun renderCard() {
        answerRow.removeAllViews()

        progressBar.progress = index.coerceAtMost(7)

        previousButton.isEnabled = lesson > 0
        progress.text = "درس ${lesson + 1}  |  واژه ${index.coerceAtMost(todayWords.size)} از ${todayWords.size}"

        if (index >= todayWords.size) {
            categoryLabel.visibility = View.GONE
            cardText.text = "آفرین!\nاین درس را کامل کردی."
            reveal.visibility = View.GONE
            speakButton.visibility = View.GONE
            progressBar.progress = 7

            val restart = MaterialButton(this).apply {
                text = "مرور دوباره واژه‌های این درس"
                isAllCaps = false
                cornerRadius = dp(18)
                setOnClickListener {
                    index = 0
                    revealed = false
                    saveProgress()
                    renderCard()
                }
            }

            answerRow.addView(
                restart,
                LinearLayout.LayoutParams(-1, dp(52))
            )

            return
        }

        val w = todayWords[index]

        categoryLabel.visibility = View.VISIBLE
        categoryLabel.text = w.category
        cardText.text = w.en

        speakButton.visibility = View.VISIBLE
        reveal.visibility = View.VISIBLE
        reveal.text = if (revealed) w.fa else "نمایش معنی"

        reveal.setOnClickListener {
            revealed = true
            reveal.text = "${w.fa}\n\nبلدی؟ پاسخ را انتخاب کن."
            showAnswers()
        }

        if (revealed) showAnswers()
    }

    private fun showAnswers() {
        answerRow.removeAllViews()

        val yes = MaterialButton(this).apply {
            text = "بلدم  ✓"
            isAllCaps = false
            cornerRadius = dp(18)
            backgroundTintList =
                ColorStateList.valueOf(Color.rgb(56, 112, 91))
            setTextColor(Color.WHITE)
            setOnClickListener { next(false) }
        }

        val no = MaterialButton(this).apply {
            text = "اشتباه کردم"
            isAllCaps = false
            cornerRadius = dp(18)
            backgroundTintList =
                ColorStateList.valueOf(Color.rgb(245, 239, 247))
            setTextColor(Color.rgb(73, 69, 79))
            strokeWidth = dp(1)
            strokeColor =
                ColorStateList.valueOf(Color.rgb(202, 196, 208))
            setOnClickListener { next(true) }
        }

        answerRow.addView(
            yes,
            LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                marginEnd = dp(6)
            }
        )

        answerRow.addView(
            no,
            LinearLayout.LayoutParams(0, dp(52), 1f).apply {
                marginStart = dp(6)
            }
        )
    }

    private fun next(wrong: Boolean) {
        if (index !in todayWords.indices) return

        if (wrong) {
            val wordId = words.indexOf(todayWords[index])
            val nextKey = "lesson_${lesson + 1}_due"

            val old = JSONArray(
                prefs.getString(nextKey, "[]")
            )

            val ids = mutableSetOf<Int>()

            for (i in 0 until old.length()) {
                ids.add(old.optInt(i, -1))
            }

            if (wordId in words.indices) {
                ids.add(wordId)
            }

            prefs.edit().putString(
                nextKey,
                JSONArray(ids.toList()).toString()
            ).apply()
        }

        index++
        saveProgress()
        revealed = false
        renderCard()
    }

    private fun saveProgress() {
        prefs.edit()
            .putInt("lesson_${lesson}_done", index)
            .putInt("current_lesson", lesson)
            .apply()
    }

    override fun onInit(status: Int) {
        if (status == TextToSpeech.SUCCESS) {
            val result = textToSpeech?.setLanguage(Locale.US)
            ttsReady = result != TextToSpeech.LANG_MISSING_DATA &&
                result != TextToSpeech.LANG_NOT_SUPPORTED
        }

        if (::speakButton.isInitialized) {
            speakButton.isEnabled = ttsReady
        }
    }

    override fun onDestroy() {
        textToSpeech?.stop()
        textToSpeech?.shutdown()
        super.onDestroy()
    }
}
