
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

    private val words = listOf(
        Word("Management","مدیریت","مبانی مدیریت"),
        Word("Leadership","رهبری","رفتار سازمانی"),
        Word("Planning","برنامه‌ریزی","مبانی مدیریت"),
        Word("Organizing","سازمان‌دهی","مبانی مدیریت"),
        Word("Controlling","کنترل","مبانی مدیریت"),
        Word("Decision-making","تصمیم‌گیری","مدیریت عمومی"),
        Word("Delegation","تفویض اختیار","منابع انسانی"),
        Word("Motivation","انگیزش","رفتار سازمانی"),
        Word("Performance","عملکرد","منابع انسانی"),
        Word("Productivity","بهره‌وری","مدیریت عملیات"),
        Word("Stakeholder","ذی‌نفع","مدیریت استراتژیک"),
        Word("Objective","هدف","برنامه‌ریزی"),
        Word("Strategy","راهبرد","مدیریت استراتژیک"),
        Word("Competitive Advantage","مزیت رقابتی","مدیریت استراتژیک"),
        Word("Organizational Culture","فرهنگ سازمانی","رفتار سازمانی"),
        Word("Recruitment","جذب نیرو","منابع انسانی"),
        Word("Training","آموزش","منابع انسانی"),
        Word("Retention","نگهداشت کارکنان","منابع انسانی"),
        Word("Budget","بودجه","مدیریت مالی"),
        Word("Revenue","درآمد","مدیریت مالی"),
        Word("Expenditure","هزینه","مدیریت مالی"),
        Word("Cash Flow","جریان نقدی","مدیریت مالی"),
        Word("Forecasting","پیش‌بینی","مدیریت مالی"),
        Word("Inventory","موجودی انبار","مدیریت عملیات"),
        Word("Supply Chain","زنجیره تأمین","مدیریت عملیات"),
        Word("Quality Assurance","تضمین کیفیت","مدیریت کیفیت"),
        Word("Risk Management","مدیریت ریسک","مدیریت پروژه"),
        Word("Project Scope","محدوده پروژه","مدیریت پروژه"),
        Word("Milestone","نقطه عطف","مدیریت پروژه"),
        Word("Deadline","مهلت نهایی","مدیریت پروژه"),
        Word("Negotiation","مذاکره","مدیریت بازرگانی"),
        Word("Customer Satisfaction","رضایت مشتری","بازاریابی"),
        Word("Market Share","سهم بازار","بازاریابی"),
        Word("Brand Awareness","آگاهی از برند","بازاریابی"),
        Word("Value Proposition","ارزش پیشنهادی","بازاریابی"),
        Word("Benchmarking","محک‌زنی","مدیریت کیفیت"),
        Word("Innovation","نوآوری","مدیریت فناوری"),
        Word("Change Management","مدیریت تغییر","رفتار سازمانی"),
        Word("Conflict Resolution","حل تعارض","منابع انسانی"),
        Word("Corporate Governance","حاکمیت شرکتی","مدیریت"),
        Word("Outsourcing","برون‌سپاری","مدیریت عملیات"),
        Word("Empowerment","توانمندسازی","منابع انسانی"),
        Word("Span of Control","حیطه نظارت","ساختار سازمانی"),
        Word("Organizational Structure","ساختار سازمانی","ساختار سازمانی"),
        Word("Key Performance Indicator","شاخص کلیدی عملکرد","مدیریت عملکرد"),
        Word("Return on Investment","بازده سرمایه‌گذاری","مدیریت مالی"),
        Word("Break-even Point","نقطه سربه‌سر","مدیریت مالی"),
        Word("Feasibility Study","مطالعه امکان‌سنجی","مدیریت پروژه"),
        Word("Sustainability","پایداری","مدیریت استراتژیک"),
        Word("Compliance","انطباق با مقررات","حاکمیت شرکتی"),
        Word("Procurement","تدارکات و خرید","مدیریت عملیات"),
        Word("Allocation","تخصیص","مدیریت منابع"),
        Word("Coordination","هماهنگی","مبانی مدیریت"),
        Word("Communication","ارتباطات","رفتار سازمانی"),
        Word("Evaluation","ارزیابی","مدیریت عملکرد"),
        Word("Compensation","جبران خدمات","منابع انسانی"),
        Word("Turnover","نرخ ترک خدمت","منابع انسانی"),
        Word("Liquidity","نقدشوندگی","مدیریت مالی"),
        Word("Asset","دارایی","مدیریت مالی"),
        Word("Liability","بدهی","مدیریت مالی"),
        Word("Equity","حقوق صاحبان سهام","مدیریت مالی")
    )

    private val prefs by lazy {
        getSharedPreferences("study", Context.MODE_PRIVATE)
    }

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

    private fun dp(value: Int): Int =
        (value * resources.displayMetrics.density).toInt()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        textToSpeech = TextToSpeech(this, this)
        buildToday()
        showScreen()
    }

    private fun buildToday() {
        val today = LocalDate.now().toString()
        val savedDate = prefs.getString("date", "") ?: ""

        if (savedDate != today) {
            val due = JSONArray(prefs.getString("wrong", "[]"))
            val dueWords = mutableListOf<Word>()

            for (i in 0 until due.length()) {
                val id = due.optInt(i, -1)
                if (id in words.indices) dueWords.add(words[id])
            }

            val dayNumber = ChronoUnit.DAYS.between(
                LocalDate.of(2026, 1, 1),
                LocalDate.now()
            ).toInt().coerceAtLeast(0)

            val chosen = mutableListOf<Word>()
            chosen.addAll(dueWords.distinctBy { it.en })

            var cursor = (dayNumber * 7) % words.size

            while (chosen.size < 7 && chosen.size < words.size) {
                val word = words[cursor]
                if (chosen.none { it.en == word.en }) {
                    chosen.add(word)
                }
                cursor = (cursor + 1) % words.size
            }

            todayWords = chosen

            prefs.edit()
                .putString("date", today)
                .putString(
                    "today",
                    JSONArray(chosen.map { words.indexOf(it) }).toString()
                )
                .putString("wrong", "[]")
                .putInt("done", 0)
                .apply()

        } else {
            val arr = JSONArray(prefs.getString("today", "[]"))
            todayWords = (0 until arr.length()).mapNotNull {
                arr.optInt(it, -1)
                    .takeIf { id -> id in words.indices }
                    ?.let { id -> words[id] }
            }
        }

        index = prefs.getInt("done", 0)
            .coerceIn(0, todayWords.size)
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
                bottomMargin = dp(24)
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

    private fun renderCard() {
        answerRow.removeAllViews()
        progressBar.progress = index.coerceAtMost(7)

        if (index >= todayWords.size) {
            progress.text = "درس امروز کامل شد"
            categoryLabel.visibility = View.GONE
            cardText.text = "آفرین!\nهر ۷ واژه را مرور کردی."
            reveal.visibility = View.GONE
            speakButton.visibility = View.GONE
            progressBar.progress = 7

            val restart = MaterialButton(this).apply {
                text = "مرور دوباره واژه‌های امروز"
                isAllCaps = false
                cornerRadius = dp(18)
                setOnClickListener {
                    index = 0
                    revealed = false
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

        progress.text = "واژه ${index + 1} از ${todayWords.size}"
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
        if (wrong) {
            val old = JSONArray(prefs.getString("wrong", "[]"))
            old.put(words.indexOf(todayWords[index]))
            prefs.edit().putString("wrong", old.toString()).apply()
        }

        index++
        prefs.edit().putInt("done", index).apply()
        revealed = false
        renderCard()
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
