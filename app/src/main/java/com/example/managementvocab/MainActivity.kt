package com.example.managementvocab

import android.app.Activity
import android.os.Bundle
import android.graphics.Typeface
import android.view.Gravity
import android.widget.*
import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Word(val en:String, val fa:String, val category:String)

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
    private val prefs by lazy { getSharedPreferences("study", Context.MODE_PRIVATE) }
    private var todayWords = listOf<Word>()
    private var index = 0
    private var revealed = false
    private lateinit var root: LinearLayout
    private lateinit var cardText: TextView
    private lateinit var speakButton: Button
    private lateinit var progress: TextView
    private lateinit var reveal: Button
    private lateinit var answerRow: LinearLayout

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
            val dayNumber = ChronoUnit.DAYS.between(LocalDate.of(2026,1,1), LocalDate.now()).toInt().coerceAtLeast(0)
            val chosen = mutableListOf<Word>()
            chosen.addAll(dueWords.distinctBy { it.en })
            var cursor = (dayNumber * 7) % words.size
            while (chosen.size < 7 && chosen.size < words.size) {
                val w = words[cursor]
                if (chosen.none { it.en == w.en }) chosen.add(w)
                cursor = (cursor + 1) % words.size
            }
            todayWords = chosen
            prefs.edit().putString("date", today).putString("today", JSONArray(chosen.map { words.indexOf(it) }).toString())
                .putString("wrong", "[]").putInt("done", 0).apply()
        } else {
            val arr = JSONArray(prefs.getString("today", "[]"))
            todayWords = (0 until arr.length()).mapNotNull { arr.optInt(it, -1).takeIf { id -> id in words.indices }?.let { words[it] } }
        }
        index = prefs.getInt("done", 0).coerceIn(0, todayWords.size)
    }

    private fun showScreen() {
        root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(28, 36, 28, 24)
            setBackgroundColor(0xFFF4F6FA.toInt())
        }
        val title = TextView(this).apply {
            text = "واژگان تخصصی مدیریت"
            textSize = 25f; setTextColor(0xFF17233C.toInt())
            typeface = Typeface.DEFAULT_BOLD; gravity = Gravity.CENTER
        }
        progress = TextView(this).apply {
            textSize = 15f; setTextColor(0xFF52627A.toInt()); gravity = Gravity.CENTER
            setPadding(0, 12, 0, 24)
        }
        cardText = TextView(this).apply {
            textSize = 27f; setTextColor(0xFF17233C.toInt()); gravity = Gravity.CENTER
            typeface = Typeface.DEFAULT_BOLD
            setPadding(16, 36, 16, 36)
        }
        val card = LinearLayout(this).apply {
            gravity = Gravity.CENTER; orientation = LinearLayout.VERTICAL
            setBackgroundColor(0xFFFFFFFF.toInt()); setPadding(12, 12, 12, 12)
            elevation = 5f
        }
        card.addView(cardText, LinearLayout.LayoutParams(-1, 210))
        speakButton = Button(this).apply {
    text = "🔊 شنیدن تلفظ آمریکایی"
    isEnabled = ttsReady
    setOnClickListener {
        val word = todayWords.getOrNull(index)
        word?.let {
            textToSpeech?.speak(it.en, TextToSpeech.QUEUE_FLUSH, null, "managelex_word")
        }
    }
}
card.addView(speakButton, LinearLayout.LayoutParams(-1, -2))
        reveal = Button(this).apply { text = "نمایش معنی" }
        answerRow = LinearLayout(this).apply { gravity = Gravity.CENTER; orientation = LinearLayout.HORIZONTAL }
        root.addView(title, LinearLayout.LayoutParams(-1, -2))
        root.addView(progress, LinearLayout.LayoutParams(-1, -2))
        root.addView(card, LinearLayout.LayoutParams(-1, -2))
        root.addView(reveal, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 20 })
        root.addView(answerRow, LinearLayout.LayoutParams(-1, -2).apply { topMargin = 12 })
        setContentView(root)
        renderCard()
    }

    private fun renderCard() {
        answerRow.removeAllViews()
        if (index >= todayWords.size) {
            progress.text = "درس امروز کامل شد"
            cardText.text = "آفرین! هر ۷ واژه را مرور کردی."
            reveal.visibility = android.view.View.GONE
            val restart = Button(this).apply { text = "مرور دوباره لغات امروز"; setOnClickListener { index=0; revealed=false; renderCard() } }
            answerRow.addView(restart)
            return
        }
        val w = todayWords[index]
        progress.text = "واژه ${index+1} از ${todayWords.size}  •  ${w.category}"
        cardText.text = w.en
        reveal.visibility = android.view.View.VISIBLE
        reveal.text = if (revealed) w.fa else "نمایش معنی"
        reveal.setOnClickListener { revealed = true; reveal.text = "${w.fa}\n\nبلدی؟ پاسخ را انتخاب کن."; showAnswers() }
        if (revealed) showAnswers()
    }

    private fun showAnswers() {
        answerRow.removeAllViews()
        val yes = Button(this).apply { text = "بلدم ✓"; setOnClickListener { next(false) } }
        val no = Button(this).apply { text = "اشتباه کردم ↻"; setOnClickListener { next(true) } }
        answerRow.addView(yes, LinearLayout.LayoutParams(0, -2, 1f))
        answerRow.addView(no, LinearLayout.LayoutParams(0, -2, 1f))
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


