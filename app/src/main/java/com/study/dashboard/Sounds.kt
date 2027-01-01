package com.study.dashboard

import android.app.Activity
import android.content.Intent
import android.content.res.ColorStateList
import android.graphics.drawable.GradientDrawable
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.*

class Sounds : Activity() {
    private lateinit var theme0: Theme
    private lateinit var scroll: ScrollView
    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun round(c: Int, r: Int = 24) = GradientDrawable().apply { setColor(c); cornerRadius = dp(r).toFloat() }
    private fun text(x: String, size: Float, color: Int, w: Int = 700) = TextView(this).apply { text = x; textSize = size; setTextColor(color); typeface = cairo(w); gravity = Gravity.CENTER }
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun params(w: Int, h: Int, weight: Float = 0f, m: Int = 4) = LinearLayout.LayoutParams(w, h, weight).apply { setMargins(dp(m), dp(m), dp(m), dp(m)) }
    private fun icon(res: Int, name: String, bg: Int, fg: Int, click: () -> Unit) = ImageView(this).apply {
        setImageResource(res); setColorFilter(fg); scaleType = ImageView.ScaleType.CENTER; contentDescription = name
        background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(bg) }
        setOnClickListener { click() }
    }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        Mixer.load(this)
        theme0 = Store(this).look
        draw()
        // نافذة عائمة فوق الشاشة الحالية
        val screen = resources.displayMetrics
        window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(0))
        window.setGravity(Gravity.BOTTOM)
        window.setLayout(screen.widthPixels - dp(20), (screen.heightPixels * 0.82f).toInt())
        window.setDimAmount(0.65f)
        window.attributes = window.attributes.apply { y = dp(10) }
    }

    private val watch by lazy { PhaseWatch(this) { theme0 = Store(this).look; draw() } }
    override fun onResume() { super.onResume(); watch.start() }
    override fun onPause() { super.onPause(); watch.stop() }

    private fun apply() {
        Mixer.save(this)
        val service = Intent(this, SoundService::class.java)
        if (Mixer.on.isEmpty()) { Mixer.stop(); stopService(service) }
        draw()
    }

    private fun start() { Mixer.play(); startForegroundService(Intent(this, SoundService::class.java)) }

    private fun slider(value: Float, change: (Float) -> Unit) = SeekBar(this).apply {
        max = 100; progress = (value * 100).toInt()
        progressTintList = ColorStateList.valueOf(theme0.focus); thumbTintList = ColorStateList.valueOf(theme0.focus)
        setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
            override fun onProgressChanged(bar: SeekBar, p: Int, user: Boolean) { if (user) change(p / 100f) }
            override fun onStartTrackingTouch(bar: SeekBar) {}
            override fun onStopTrackingTouch(bar: SeekBar) { Mixer.save(this@Sounds) }
        })
    }

    private fun draw() {
        val th = theme0
        val y = if (::scroll.isInitialized) scroll.scrollY else 0
        val root = column().apply { background = round(th.bg, 32); clipToOutline = true; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val body = column().apply { setPadding(dp(16), dp(12), dp(16), dp(12)) }
        val head = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        head.addView(text("الأصوات", 26f, th.ink, 900).apply { gravity = Gravity.START }, params(0, -2, 1f, 6))
        head.addView(text("✕", 20f, th.ink).apply { background = round(th.card, 30); contentDescription = "إغلاق"; setOnClickListener { finish() } }, params(dp(44), dp(44)))
        body.addView(head)
        listOf("الضوضاء" to NOISE, "طبيعة" to NATURE).forEach { (title, sounds) ->
            body.addView(text(title, 16f, th.muted).apply { gravity = Gravity.START }, params(-1, -2, m = 8))
            sounds.chunked(3).forEach { group ->
                val line = LinearLayout(this)
                group.forEach { s ->
                    val active = Mixer.on.containsKey(s.key)
                    val cell = column().apply { gravity = Gravity.CENTER_HORIZONTAL }
                    val toggle = { if (active) { Mixer.on.remove(s.key) } else { Mixer.on[s.key] = Mixer.volume(this, s.key); start() }; apply() }
                    cell.addView(icon(s.icon, s.name, if (active) th.focus else th.card, if (active) DARK else th.focus) { toggle() }, params(dp(66), dp(66)))
                    cell.addView(text(s.name, 12f, if (active) th.focus else th.muted))
                    line.addView(cell, params(0, -2, 1f))
                }
                repeat(3 - group.size) { line.addView(View(this), params(0, 1, 1f)) }
                body.addView(line)
            }
        }
        val playing = (NOISE + NATURE).filter { Mixer.on.containsKey(it.key) }
        if (playing.isNotEmpty()) {
            val card = column().apply { background = round(th.card); setPadding(dp(14), dp(10), dp(14), dp(12)) }
            playing.forEach { s ->
                val line = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
                line.addView(text(s.name, 13f, th.ink).apply { gravity = Gravity.START }, params(0, -2, 1f))
                line.addView(text("✕", 18f, th.muted).apply { setOnClickListener { Mixer.save(this@Sounds); Mixer.on.remove(s.key); apply() } }, params(dp(40), dp(40), m = 0))
                card.addView(line)
                card.addView(slider(Mixer.on[s.key] ?: 0.6f) { Mixer.on[s.key] = it })
            }
            card.addView(text("مستوى الكل", 13f, th.muted).apply { gravity = Gravity.START }, params(-1, -2, m = 6))
            card.addView(slider(Mixer.master) { Mixer.master = it })
            body.addView(card, params(-1, -2, m = 8))
        }
        scroll = ScrollView(this).apply { addView(body); post { scrollTo(0, y) } }
        root.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        if (playing.isNotEmpty()) {
            val bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(th.card); setPadding(dp(16), dp(8), dp(16), dp(8)) }
            val on = Mixer.playing
            bar.addView(icon(if (on) R.drawable.i_pause else R.drawable.i_play, if (on) "إيقاف مؤقت" else "تشغيل", th.focus, DARK) {
                if (on) { Mixer.stop(); stopService(Intent(this, SoundService::class.java)) } else start()
                draw()
            }, params(dp(56), dp(56)))
            bar.addView(text(if (on) "يعمل الآن: " + playing.size else "متوقف مؤقتاً", 14f, th.ink).apply { gravity = Gravity.START }, params(0, -2, 1f, 10))
            bar.addView(text("إيقاف الكل", 14f, th.focus, 900).apply { setPadding(dp(10), dp(12), dp(10), dp(12)); setOnClickListener { Mixer.save(this@Sounds); Mixer.on.clear(); apply() } })
            root.addView(bar)
        }
        setContentView(root)
    }
}
