
package com.example.managementvocab

import android.app.Activity
import android.app.AlertDialog
import android.os.Bundle
import android.os.Build
import android.view.WindowInsets
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.View
import android.view.ViewGroup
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
    private var darkMode = false
    private var dailyGoal = 7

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

    private val purple = Color.rgb(103, 80, 164)

    private val persianTypeface by lazy {
        resources.getFont(R.font.b_mitra)
    }

    // رنگ‌های شیشه‌ای
    private fun glassFill(): Int =
        if (darkMode) Color.argb(125, 58, 53, 72)
        else Color.argb(185, 255, 255, 255)

    private fun glassStroke(): Int =
        if (darkMode) Color.argb(115, 190, 175, 225)
        else Color.argb(190, 255, 255, 255)

    private fun glassDrawable(
        radius: Int,
        fill: Int = glassFill(),
        stroke: Int = glassStroke()
    ): GradientDrawable {
        return GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            intArrayOf(
                if (darkMode) Color.argb(165, 100, 85, 125)
                else Color.argb(220, 255, 255, 255),
                fill,
                if (darkMode) Color.argb(100, 65, 58, 82)
                else Color.argb(155, 237, 230, 250)
            )
        ).apply {
            cornerRadius = dp(radius).toFloat()
            setStroke(dp(1), stroke)
        }
    }

    private fun pageBackground(): GradientDrawable =
        GradientDrawable(
            GradientDrawable.Orientation.TL_BR,
            if (darkMode) {
                intArrayOf(
                    Color.rgb(24, 22, 31),
                    Color.rgb(42, 34, 57),
                    Color.rgb(25, 25, 34)
                )
            } else {
                intArrayOf(
                    Color.rgb(238, 232, 250),
                    Color.rgb(250, 248, 255),
                    Color.rgb(226, 237, 250)
                )
            }
        )

    private fun applyPersianFont(view: View) {
        if (view is TextView) {
            val hasPersian = view.text.any {
                it in '\u0600'..'\u06FF' ||
                    it in '\uFB50'..'\uFDFF' ||
                    it in '\uFE70'..'\uFEFF'
            }

            if (hasPersian) {
                val originalSize = (view.tag as? Float) ?: view.textSize.also {
                    view.tag = it
                }

                val extraSize = android.util.TypedValue.applyDimension(
                    android.util.TypedValue.COMPLEX_UNIT_SP,
                    2f,
                    resources.displayMetrics
                )

                view.setTextSize(
                    android.util.TypedValue.COMPLEX_UNIT_PX,
                    originalSize + extraSize
                )

                view.gravity = Gravity.CENTER
                view.textAlignment = View.TEXT_ALIGNMENT_CENTER

                val style = if (
                    ((view.typeface?.style ?: Typeface.NORMAL) and Typeface.BOLD) != 0
                ) Typeface.BOLD else Typeface.NORMAL

                view.typeface = Typeface.create(persianTypeface, style)
            }
        }

        if (view is ViewGroup) {
            for (i in 0 until view.childCount) {
                applyPersianFont(view.getChildAt(i))
            }
        }
    }

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    private fun bgColor(): Int =
        if (darkMode) Color.rgb(25, 24, 30) else Color.rgb(248, 247, 255)

    private fun cardColor(): Int =
        if (darkMode) Color.rgb(42, 40, 49) else Color.WHITE

    private fun textColor(): Int =
        if (darkMode) Color.rgb(245, 240, 250) else Color.rgb(29, 27, 32)

    private fun secondaryColor(): Int =
        if (darkMode) Color.rgb(195, 188, 207) else Color.rgb(73, 69, 79)

    private fun todayLesson(): Int {
        return ChronoUnit.DAYS.between(
            LocalDate.of(2026, 1, 1),
            LocalDate.now()
        ).toInt().coerceAtLeast(0)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        textToSpeech = TextToSpeech(this, this)

        darkMode = prefs.getBoolean("dark_mode", false)
        dailyGoal = prefs.getInt("daily_goal", 7).coerceIn(5, 15)

        val savedLesson = prefs.getInt("current_lesson", 0)
        lesson = maxOf(savedLesson, todayLesson())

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
            val oldWords = JSONArray(prefs.getString("today", "[]"))

            if (oldWords.length() > 0) {
                prefs.edit()
                    .putString(currentKey, oldWords.toString())
                    .putInt("lesson_${lesson}_done", prefs.getInt("done", 0))
                    .apply()
            }

            val oldWrong = JSONArray(prefs.getString("wrong", "[]"))

            if (oldWrong.length() > 0) {
                val nextKey = "lesson_${lesson + 1}_due"
                val existing = JSONArray(prefs.getString(nextKey, "[]"))
                val ids = mutableSetOf<Int>()

                for (i in 0 until existing.length()) {
                    ids.add(existing.optInt(i, -1))
                }

                for (i in 0 until oldWrong.length()) {
                    val id = oldWrong.optInt(i, -1)
                    if (id in words.indices) ids.add(id)
                }

                prefs.edit().putString(
                    nextKey, JSONArray(ids.toList()).toString()
                ).apply()
            }
        }
    }

    private fun loadLesson() {
        val key = "lesson_${lesson}_words"

        if (!prefs.contains(key)) createLesson(lesson)

        val dueKey = "lesson_${lesson}_due"
        val due = JSONArray(prefs.getString(dueKey, "[]"))

        if (due.length() > 0) {
            val existing = JSONArray(prefs.getString(key, "[]"))
            val ids = mutableListOf<Int>()

            for (i in 0 until existing.length()) {
                val id = existing.optInt(i, -1)
                if (id in words.indices && id !in ids) ids.add(id)
            }

            for (i in 0 until due.length()) {
                val id = due.optInt(i, -1)
                if (id in words.indices && id !in ids) ids.add(id)
            }

            prefs.edit()
                .putString(key, JSONArray(ids).toString())
                .remove(dueKey)
                .apply()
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
        val due = JSONArray(prefs.getString(dueKey, "[]"))
        val chosenIds = mutableListOf<Int>()

        for (i in 0 until due.length()) {
            val id = due.optInt(i, -1)
            if (id in words.indices && id !in chosenIds) chosenIds.add(id)
        }

        var cursor = prefs.getInt(
            "next_word_cursor", (number * 7) % words.size
        )

        var added = 0
        while (added < dailyGoal && added < words.size) {
            val id = cursor % words.size

            if (id !in chosenIds) {
                chosenIds.add(id)
                added++
            }

            cursor = (cursor + 1) % words.size
            if (chosenIds.size >= words.size) break
        }

        prefs.edit()
            .putString("lesson_${number}_words", JSONArray(chosenIds).toString())
            .putInt("lesson_${number}_done", 0)
            .putInt("next_word_cursor", cursor)
            .apply()
    }

    private fun showScreen() {
        window.statusBarColor = bgColor()
        window.navigationBarColor = bgColor()

        window.decorView.systemUiVisibility =
            if (darkMode) 0 else
                View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR or
                View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR

        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(22), dp(22), dp(22), dp(24))
            background = pageBackground()
        }

        val header = TextView(this).apply {
            text = "ManageLeX"
            textSize = 14f
            letterSpacing = 0.08f
            setTextColor(if (darkMode) Color.rgb(205, 185, 255) else purple)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }

        val title = TextView(this).apply {
            text = "واژگان تخصصی مدیریت"
            textSize = 25f
            setTextColor(textColor())
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
            gravity = Gravity.CENTER
            setPadding(0, dp(8), 0, dp(4))
        }

        // نوار شیشه‌ای پایین صفحه
        val bottomBar = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
            setPadding(dp(8), dp(6), dp(8), dp(6))
            background = glassDrawable(24)
            elevation = dp(12).toFloat()
            clipToOutline = true
        }

        val learnedButton = MaterialButton(this).apply {
            text = "واژه‌های من"
            isAllCaps = false
            textSize = 15f
            cornerRadius = dp(16)
            backgroundTintList = ColorStateList.valueOf(
                if (darkMode) Color.argb(110, 100, 85, 125)
                else Color.argb(130, 255, 255, 255)
            )
            strokeWidth = dp(1)
            strokeColor = ColorStateList.valueOf(glassStroke())
            setTextColor(textColor())
            setOnClickListener { showLearnedWordsDialog() }
        }

        val statsButton = MaterialButton(this).apply {
            text = "تقویم یادگیری"
            isAllCaps = false
            textSize = 15f
            cornerRadius = dp(16)
            backgroundTintList = ColorStateList.valueOf(
                if (darkMode) Color.argb(110, 100, 85, 125)
                else Color.argb(130, 255, 255, 255)
            )
            strokeWidth = dp(1)
            strokeColor = ColorStateList.valueOf(glassStroke())
            setTextColor(textColor())
            setOnClickListener { showStatsDialog() }
        }

        val settingsButton = TextView(this).apply {
            contentDescription = "تنظیمات"
            text = "⚙"
            textSize = 27f
            gravity = Gravity.CENTER
            setTextColor(if (darkMode) Color.rgb(225, 210, 255) else purple)
            setPadding(dp(6), dp(4), dp(6), dp(4))
            background = glassDrawable(16)
            elevation = dp(3).toFloat()
            setOnClickListener { showSettingsDialog() }
        }

        bottomBar.addView(
            learnedButton,
            LinearLayout.LayoutParams(0, dp(46), 1f).apply {
                marginEnd = dp(4)
            }
        )

        bottomBar.addView(
            statsButton,
            LinearLayout.LayoutParams(0, dp(46), 1.25f).apply {
                marginStart = dp(4)
                marginEnd = dp(4)
            }
        )

        bottomBar.addView(
            settingsButton,
            LinearLayout.LayoutParams(dp(50), dp(46)).apply {
                marginStart = dp(4)
            }
        )

        progress = TextView(this).apply {
            textSize = 16f
            setTextColor(secondaryColor())
            gravity = Gravity.CENTER
            setPadding(0, dp(12), 0, dp(12))
        }

        progressBar = LinearProgressIndicator(this).apply {
            trackThickness = dp(7)
            trackCornerRadius = dp(8)
            setIndicatorColor(if (darkMode) Color.rgb(205, 185, 255) else purple)
            trackColor = if (darkMode) Color.rgb(75, 68, 88) else Color.rgb(230, 224, 240)
            max = todayWords.size.coerceAtLeast(1)
            progress = 0
        }

        lessonNav = LinearLayout(this).apply {
            gravity = Gravity.CENTER
            orientation = LinearLayout.HORIZONTAL
        }

        previousButton = MaterialButton(this).apply {
            text = "درس قبلی"
            isAllCaps = false
            textSize = 17f
            cornerRadius = dp(16)
            backgroundTintList = ColorStateList.valueOf(glassFill())
            strokeWidth = dp(1)
            strokeColor = ColorStateList.valueOf(glassStroke())
            setTextColor(textColor())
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
            textSize = 17f
            cornerRadius = dp(16)
            backgroundTintList = ColorStateList.valueOf(purple)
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
            textSize = 15f
            setTextColor(secondaryColor())
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(7), dp(14), dp(7))
            background = glassDrawable(
                30,
                if (darkMode) Color.argb(100, 110, 90, 140)
                else Color.argb(130, 235, 226, 250)
            )
        }

        cardText = TextView(this).apply {
            textSize = 30f
            setTextColor(textColor())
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
            cardElevation = dp(10).toFloat()
            strokeWidth = dp(1)
            strokeColor = glassStroke()
            setCardBackgroundColor(glassFill())
            isClickable = false
            addView(cardContent)
        }

        speakButton = MaterialButton(this).apply {
            text = "شنیدن تلفظ آمریکایی"
            isAllCaps = false
            textSize = 16f
            cornerRadius = dp(18)
            setTextColor(textColor())
            backgroundTintList = ColorStateList.valueOf(glassFill())
            strokeWidth = dp(1)
            strokeColor = ColorStateList.valueOf(glassStroke())
            elevation = dp(4).toFloat()
            isEnabled = ttsReady

            setOnClickListener {
                todayWords.getOrNull(index)?.let {
                    textToSpeech?.speak(
                        it.en, TextToSpeech.QUEUE_FLUSH, null, "managelex_word"
                    )
                }
            }
        }

        reveal = MaterialButton(this).apply {
            text = "نمایش معنی"
            isAllCaps = false
            textSize = 18f
            cornerRadius = dp(18)
            backgroundTintList = ColorStateList.valueOf(purple)
            setTextColor(Color.WHITE)
            elevation = dp(7).toFloat()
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
            LinearLayout.LayoutParams(-1, dp(56)).apply {
                bottomMargin = dp(10)
            }
        )

        root.addView(
            reveal,
            LinearLayout.LayoutParams(-1, dp(62)).apply {
                bottomMargin = dp(12)
            }
        )

        root.addView(answerRow, LinearLayout.LayoutParams(-1, -2))

        val scrollView = ScrollView(this).apply {
            isFillViewport = true
            clipToPadding = false
            addView(root)
        }

        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            background = pageBackground()

            addView(
                scrollView,
                LinearLayout.LayoutParams(-1, 0, 1f)
            )

            addView(
                bottomBar,
                LinearLayout.LayoutParams(-1, dp(66)).apply {
                    setMargins(dp(12), dp(5), dp(12), dp(5))
                }
            )
        }

        page.setOnApplyWindowInsetsListener { _, insets ->
            val bottomInset = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                insets.getInsets(WindowInsets.Type.navigationBars()).bottom
            } else {
                insets.systemWindowInsetBottom
            }

            val params = bottomBar.layoutParams as LinearLayout.LayoutParams
            params.bottomMargin = dp(5) + bottomInset
            bottomBar.layoutParams = params
            insets
        }

        setContentView(page)
        renderCard()
        applyPersianFont(page)
    }

    private fun openLesson() {
        prefs.edit().putInt("current_lesson", lesson).apply()
        loadLesson()
        showScreen()
    }

    private fun renderCard() {
        answerRow.removeAllViews()

        progressBar.max = todayWords.size.coerceAtLeast(1)
        progressBar.progress = index.coerceAtMost(todayWords.size)

        previousButton.isEnabled = lesson > 0
        progress.text =
            "درس ${lesson + 1}  |  واژه ${index.coerceAtMost(todayWords.size)} از ${todayWords.size}"

        if (index >= todayWords.size) {
            categoryLabel.visibility = View.GONE
            cardText.text = "آفرین!\nاین درس را کامل کردی."
            reveal.visibility = View.GONE
            speakButton.visibility = View.GONE
            progressBar.progress = todayWords.size

            val restart = MaterialButton(this).apply {
                text = "مرور دوباره واژه‌های این درس"
                isAllCaps = false
                textSize = 17f
                cornerRadius = dp(18)
                setOnClickListener {
                    index = 0
                    revealed = false
                    saveProgress()
                    renderCard()
                }
            }

            answerRow.addView(restart, LinearLayout.LayoutParams(-1, dp(56)))
            applyPersianFont(root)
            return
        }

        val w = todayWords[index]

        categoryLabel.visibility = View.VISIBLE
        categoryLabel.text = w.category
        cardText.text = w.en

        speakButton.visibility = View.VISIBLE
        reveal.visibility = View.VISIBLE

        reveal.text = if (revealed) {
            "${w.fa}\n\nبلدی؟ پاسخ را انتخاب کن."
        } else {
            "نمایش معنی"
        }

        reveal.textSize = if (revealed) 22f else 18f
        reveal.typeface = Typeface.create(persianTypeface, Typeface.BOLD)

        reveal.setOnClickListener {
            revealed = true
            reveal.text = "${w.fa}\n\nبلدی؟ پاسخ را انتخاب کن."
            reveal.textSize = 22f
            reveal.typeface = Typeface.create(persianTypeface, Typeface.BOLD)
            showAnswers()
            applyPersianFont(root)
        }

        if (revealed) showAnswers()
        applyPersianFont(root)
    }

    private fun showAnswers() {
        answerRow.removeAllViews()

        val yes = MaterialButton(this).apply {
            text = "بلدم  ✓"
            isAllCaps = false
            textSize = 17f
            cornerRadius = dp(18)
            backgroundTintList = ColorStateList.valueOf(Color.rgb(56, 112, 91))
            setTextColor(Color.WHITE)
            setOnClickListener { next(false) }
        }

        val no = MaterialButton(this).apply {
            text = "اشتباه کردم"
            isAllCaps = false
            textSize = 17f
            cornerRadius = dp(18)
            backgroundTintList = ColorStateList.valueOf(glassFill())
            setTextColor(textColor())
            strokeWidth = dp(1)
            strokeColor = ColorStateList.valueOf(glassStroke())
            setOnClickListener { next(true) }
        }

        answerRow.addView(
            yes,
            LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                marginEnd = dp(6)
            }
        )

        answerRow.addView(
            no,
            LinearLayout.LayoutParams(0, dp(56), 1f).apply {
                marginStart = dp(6)
            }
        )
    }

    private fun next(wrong: Boolean) {
        if (index !in todayWords.indices) return

        val currentWord = todayWords[index]
        val wordId = words.indexOf(currentWord)

        val today = LocalDate.now().toString()
        val studiedDays = readStringSet("study_days").toMutableSet()
        studiedDays.add(today)

        val editor = prefs.edit().putStringSet("study_days", studiedDays)

        if (wrong) {
            editor.putInt(
                "answers_wrong",
                prefs.getInt("answers_wrong", 0) + 1
            )

            val nextKey = "lesson_${lesson + 1}_due"
            val old = JSONArray(prefs.getString(nextKey, "[]"))
            val ids = mutableSetOf<Int>()

            for (i in 0 until old.length()) ids.add(old.optInt(i, -1))
            if (wordId in words.indices) ids.add(wordId)

            editor.putString(nextKey, JSONArray(ids.toList()).toString())
        } else {
            editor.putInt(
                "answers_correct",
                prefs.getInt("answers_correct", 0) + 1
            )

            val mastered = readIntSet("mastered_ids").toMutableSet()
            if (wordId in words.indices) mastered.add(wordId)

            editor.putString(
                "mastered_ids",
                JSONArray(mastered.toList()).toString()
            )
        }

        editor.apply()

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

    private fun readStringSet(key: String): Set<String> {
        return prefs.getStringSet(key, emptySet())?.toSet() ?: emptySet()
    }

    private fun readIntSet(key: String): Set<Int> {
        val arr = JSONArray(prefs.getString(key, "[]"))
        return (0 until arr.length()).map {
            arr.optInt(it, -1)
        }.filter { it >= 0 }.toSet()
    }

    private fun showLearnedWordsDialog() {
        val learnedIds = readIntSet("mastered_ids")
            .filter { it in words.indices }
            .sorted()

        val learnedWords = learnedIds.map { words[it] }

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(16), dp(8), dp(16), dp(8))
        }

        val search = EditText(this).apply {
            hint = "جست‌وجوی کلمه، معنی یا دسته‌بندی"
            textSize = 18f
            maxLines = 1
        }

        val countLabel = TextView(this).apply {
            text = "تعداد واژه‌های یادگرفته‌شده: ${learnedWords.size}"
            textSize = 17f
            setTextColor(textColor())
            setPadding(0, dp(8), 0, dp(8))
        }

        val listView = ListView(this)
        val adapter = ArrayAdapter(
            this,
            android.R.layout.simple_list_item_1,
            learnedWords.map {
                "${it.en}\n${it.fa}\n${it.category}"
            }.toMutableList()
        )

        listView.adapter = adapter

        search.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(
                s: CharSequence?, start: Int, count: Int, after: Int
            ) {}

            override fun onTextChanged(
                s: CharSequence?, start: Int, before: Int, count: Int
            ) {
                val query = s.toString().trim().lowercase()

                val filtered = learnedWords.filter {
                    it.en.lowercase().contains(query) ||
                        it.fa.contains(query) ||
                        it.category.contains(query)
                }

                adapter.clear()
                adapter.addAll(filtered.map {
                    "${it.en}\n${it.fa}\n${it.category}"
                })

                countLabel.text =
                    "نمایش ${filtered.size} از ${learnedWords.size} واژه"
            }

            override fun afterTextChanged(s: android.text.Editable?) {}
        })

        if (learnedWords.isEmpty()) {
            countLabel.text = "هنوز واژه‌ای را با گزینه «بلدم» ثبت نکرده‌ای."
        }

        layout.addView(search)
        layout.addView(countLabel)
        layout.addView(
            listView,
            LinearLayout.LayoutParams(-1, dp(360))
        )

        applyPersianFont(layout)

        AlertDialog.Builder(this)
            .setTitle("واژه‌های یادگرفته‌شده")
            .setView(layout)
            .setPositiveButton("بستن", null)
            .show()
    }

    private fun showSettingsDialog() {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(12), dp(22), dp(8))
        }

        val goalLabel = TextView(this).apply {
            text = "تعداد واژه‌های جدید در هر درس"
            textSize = 18f
            setTextColor(textColor())
        }

        val choices = listOf("5", "7", "10", "15")
        val goalSpinner = Spinner(this)

        goalSpinner.adapter = ArrayAdapter(
            this,
            android.R.layout.simple_spinner_dropdown_item,
            choices
        )

        goalSpinner.setSelection(
            choices.indexOf(dailyGoal.toString()).coerceAtLeast(0)
        )

        val darkSwitch = Switch(this).apply {
            text = "حالت تاریک"
            textSize = 18f
            setTextColor(textColor())
            isChecked = darkMode
            setPadding(0, dp(18), 0, dp(8))
        }

        layout.addView(goalLabel)
        layout.addView(goalSpinner)
        layout.addView(darkSwitch)

        applyPersianFont(layout)

        AlertDialog.Builder(this)
            .setTitle("تنظیمات ManageLeX")
            .setView(layout)
            .setNegativeButton("انصراف", null)
            .setPositiveButton("ذخیره") { _, _ ->
                val newGoal =
                    choices[goalSpinner.selectedItemPosition].toInt()

                val newDark = darkSwitch.isChecked

                prefs.edit()
                    .putInt("daily_goal", newGoal)
                    .putBoolean("dark_mode", newDark)
                    .apply()

                dailyGoal = newGoal
                darkMode = newDark
                showScreen()
            }
            .show()
    }

    private fun showStatsDialog() {
        val correct = prefs.getInt("answers_correct", 0)
        val wrong = prefs.getInt("answers_wrong", 0)
        val total = correct + wrong
        val mastered = readIntSet("mastered_ids").size
        val days = readStringSet("study_days").sorted()

        val accuracy = if (total == 0) 0 else correct * 100 / total

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(8), dp(18), dp(8))
        }

        val summary = TextView(this).apply {
            text = "واژه‌های یادگرفته‌شده: $mastered از ${words.size}\n" +
                "پاسخ‌های درست: $correct\n" +
                "پاسخ‌های اشتباه: $wrong\n" +
                "درصد پاسخ درست: $accuracy٪\n" +
                "روزهای مطالعه: ${days.size}"

            textSize = 18f
            setTextColor(textColor())
            setLineSpacing(dp(5).toFloat(), 1f)
        }

        val calendarTitle = TextView(this).apply {
            text = "\nتقویم مطالعه\nروزهای مطالعه‌شده با رنگ مشخص شده‌اند."
            textSize = 17f
            typeface = Typeface.DEFAULT_BOLD
            setTextColor(textColor())
            setPadding(0, dp(12), 0, dp(4))
        }

        val calendar = CalendarView(this).apply {
            setDate(System.currentTimeMillis(), false, false)

            setOnDateChangeListener { _, year, month, day ->
                val selected =
                    LocalDate.of(year, month + 1, day).toString()

                val message = if (selected in days) {
                    "در تاریخ $selected مطالعه داشتی."
                } else {
                    "در تاریخ $selected مطالعه‌ای ثبت نشده است."
                }

                Toast.makeText(
                    this@MainActivity,
                    message,
                    Toast.LENGTH_SHORT
                ).show()
            }
        }

        val daysText = TextView(this).apply {
            text = if (days.isEmpty()) {
                "هنوز روزی برای مطالعه ثبت نشده است."
            } else {
                "تاریخ‌های مطالعه:\n" + days.joinToString("\n")
            }

            textSize = 16f
            setTextColor(secondaryColor())
            setPadding(0, dp(8), 0, dp(4))
        }

        layout.addView(summary)
        layout.addView(calendarTitle)
        layout.addView(
            calendar,
            LinearLayout.LayoutParams(-1, dp(300))
        )
        layout.addView(daysText)

        applyPersianFont(layout)

        AlertDialog.Builder(this)
            .setTitle("آمار یادگیری")
            .setView(ScrollView(this).apply {
                addView(layout)
            })
            .setPositiveButton("بستن", null)
            .show()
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
