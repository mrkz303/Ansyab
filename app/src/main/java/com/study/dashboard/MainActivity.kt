package com.study.dashboard

import android.app.Activity
import android.app.AlertDialog
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.text.InputType
import android.view.Gravity
import android.view.View
import android.widget.*
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale


open class MainActivity : Activity() {
    private lateinit var s: Store
    private lateinit var box: LinearLayout
    private val BG get() = s.look.bg
    private val CARD get() = s.look.card
    private val LINE get() = s.look.line
    private val INK get() = s.look.ink
    private val MUTED get() = s.look.muted
    private val ACCENT get() = s.look.focus

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        s = Store(this)
        window.statusBarColor = BG
        box = column().apply { layoutDirection = View.LAYOUT_DIRECTION_RTL; setPadding(dp(16), dp(16), dp(16), dp(24)) }
        setContentView(withNav(ScrollView(this).apply { setBackgroundColor(BG); addView(box) }, if (this is SettingsPage) 3 else 0))
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        if (state == null && intent.getBooleanExtra("add", false)) edit(null)
        if (state == null && intent.action == android.content.Intent.ACTION_SEND) askLink(this, intent.getStringExtra(android.content.Intent.EXTRA_TEXT) ?: "") { changed() }
    }

    private val watch by lazy { PhaseWatch(this) { changed() } }
    override fun onResume() { super.onResume(); changed(); if (this is SettingsPage) watch.start() }
    override fun onPause() { super.onPause(); watch.stop() }

    private fun dp(v: Int) = (v * resources.displayMetrics.density).toInt()
    private fun column() = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
    private fun shape(color: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(24).toFloat() }
    private fun tv(t: String, size: Float = 15f, color: Int = INK) = TextView(this).apply { text = t; textSize = size; setTextColor(color) }
    private fun pill(t: String, bg: Int = LINE, fg: Int = INK, click: () -> Unit) = tv(t, 14f, fg).apply {
        gravity = Gravity.CENTER; background = shape(bg); setPadding(dp(14), dp(12), dp(14), dp(12)); setOnClickListener { click() }
    }
    private fun row(vararg v: View) = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; v.forEach { addView(it) } }
    private fun LinearLayout.grow(v: View, w: Float = 1f) =
        addView(v, LinearLayout.LayoutParams(0, -2, w).apply { setMargins(dp(4), dp(4), dp(4), dp(4)) })
    private fun card() = column().also {
        it.background = shape(CARD); it.setPadding(dp(14), dp(14), dp(14), dp(14))
        box.addView(it, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(16), 0, dp(16), dp(12)) })
    }
    private fun act(a: String) { Widget().onReceive(this, android.content.Intent(a)); changed() }
    override fun onWindowFocusChanged(focused: Boolean) { super.onWindowFocusChanged(focused); if (focused) { immersive(full); if (s.timer != shown) changed() } }

    private var more = false
    private var full = false
    private var shown: Timer? = null

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (full) { full = false; changed() } else finish() }

    private fun box(color: Int, r: Int) = GradientDrawable().apply { setColor(color); cornerRadius = dp(r).toFloat() }
    private fun cText(x: String, size: Float, color: Int, w: Int = 700) = tv(x, size, color).apply { typeface = cairo(w); includeFontPadding = false; gravity = Gravity.CENTER }
    private fun button(icon: Int, text: String, bg: Int, fg: Int, r: Int, size: Float, iconColor: Int? = null, click: () -> Unit) = LinearLayout(this).apply {
        gravity = Gravity.CENTER; background = box(bg, r); setOnClickListener { click() }
        if (icon != 0) addView(ImageView(context).apply {
            setImageResource(icon)
            setColorFilter(iconColor ?: if (text.isEmpty()) DARK else fg)
        })
        if (text.isNotEmpty()) addView(cText(text, size, fg, 900).apply { setPadding(dp(8), 0, dp(8), 0) })
    }
    private fun at(w: Int, h: Int, side: Int = 0, top: Int = 0, weight: Float = 0f) =
        LinearLayout.LayoutParams(w, h, weight).apply { setMargins(dp(side), dp(top), dp(side), 0) }

    private fun applyStatusBar(color: Int) {
        window.statusBarColor = color
        val luminance = (0.2126 * android.graphics.Color.red(color) +
            0.7152 * android.graphics.Color.green(color) +
            0.0722 * android.graphics.Color.blue(color)) / 255.0
        window.insetsController?.setSystemBarsAppearance(if (luminance > 0.55) 8 else 0, 8)
        window.decorView.findViewWithTag<View>("app-root")?.setBackgroundColor(color)
    }

    private fun changed() {
        Widget.refresh(this)
        box.removeAllViews()
        box.setPadding(0, 0, 0, dp(32))
        if (this is SettingsPage) { drawSettings(); return }
        val today = LocalDate.now()
        val t = s.timer
        val switched = shown.let { it != null && it.focus != t.focus }
        shown = t
        val th = s.look
        val isOcean = s.themeId == 1
        val heroFg = if (isOcean) 0xFFF4F7FF.toInt() else DARK
        if (switched) announce(s, t.focus)
        val statusColor = if (isOcean) 0xFF101D43.toInt() else th.grad[1]
        applyStatusBar(statusColor)
        window.navigationBarColor = th.bg
        (box.parent as View).setBackgroundColor(th.bg)
        paintNav(0)

        val hero = column().apply {
            background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, th.grad).apply {
                val r = dp(40).toFloat()
                cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
            }
            setPadding(dp(28), dp(36), dp(28), dp(30))
        }
        val head = row(cText(if (t.focus) "وقت التركيز" else t.title + " ☕", if (t.focus) 17f else 24f, heroFg, 900))
        head.addView(View(this), at(0, 1, weight = 1f))
        fun tool(res: Int, name: String, active: Boolean, click: () -> Unit) = ImageView(this).apply {
            setImageResource(res)
            setColorFilter(if (isOcean) { if (active) 0xFF12295E.toInt() else heroFg } else { if (active) -1 else DARK })
            scaleType = ImageView.ScaleType.CENTER; contentDescription = name
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(if (isOcean) { if (active) 0xFFEAF1FF.toInt() else 0x24FFFFFF } else { if (active) DARK else 0x26160A08 }) }
            setOnClickListener { click() }
        }
        head.addView(tool(R.drawable.s_head, "الأصوات", Mixer.playing) { startActivity(android.content.Intent(this, Sounds::class.java)) }, at(dp(44), dp(44), 6))
        head.addView(tool(R.drawable.i_full, "ملء الشاشة", false) { full = !full; changed() }, at(dp(44), dp(44)))
        hero.addView(head, -1, -2)
        val time = if (t.end > 0) Chronometer(this).apply {
            isCountDown = true
            base = android.os.SystemClock.elapsedRealtime() + t.end - System.currentTimeMillis()
            setOnChronometerTickListener { if (s.timer != t || t.end in 1..System.currentTimeMillis()) changed() }
            start()
        } else TextView(this).apply { text = clock(t.remaining(System.currentTimeMillis(), s.cfg)) }
        time.textSize = 100f
        time.setTextColor(heroFg)
        time.gravity = Gravity.CENTER
        time.typeface = cairo(900)
        time.includeFontPadding = false
        time.layoutDirection = View.LAYOUT_DIRECTION_LTR
        hero.addView(time, -1, -2)
        val done = s.sessions(today)
        (0 until s.goal).chunked(15).forEach { group ->
            val line = row().apply { gravity = Gravity.CENTER; contentDescription = "الجولات $done من ${s.goal}" }
            group.forEach { i ->
                line.addView(View(this).apply {
                    background = GradientDrawable().apply { shape = GradientDrawable.OVAL; if (i < done) setColor(heroFg) else setStroke(dp(if (i == done) 3 else 1), heroFg) }
                }, at(dp(11), dp(11), 4))
            }
            hero.addView(line, at(-1, -2, top = 6))
        }
        hero.addView(cText(if (!t.focus) "قم تحرك واشرب ماء" else s.linkedName ?: "اختر مهمة من القائمة", 19f, heroFg), -1, -2)
        val controls = row()
        val controlIcon = if (isOcean) heroFg else DARK
        val playBg = if (isOcean) 0xFFEAF1FF.toInt() else DARK
        val playFg = if (isOcean) 0xFF12295E.toInt() else -1
        controls.addView(button(R.drawable.i_reset, "", th.soft, controlIcon, 22, 0f, iconColor = controlIcon) { act("reset") }, at(dp(64), dp(64)))
        controls.addView(button(if (t.end > 0) R.drawable.i_pause else R.drawable.i_play, if (t.end > 0) "إيقاف" else if (t.left > 0) "استكمال" else "ابدأ", playBg, playFg, 22, 22f, iconColor = playFg) { act("toggle") }, at(0, dp(64), 10, weight = 1f))
        controls.addView(button(R.drawable.i_skip, "", th.soft, controlIcon, 22, 0f, iconColor = controlIcon) { act("skip") }, at(dp(64), dp(64)))
        hero.addView(controls, at(-1, -2, top = 20))
        hero.background = if (isOcean) OceanScene(t, s.cfg, dp(40).toFloat()) else Liquid(t, th.grad, dp(40).toFloat())
        box.addView(hero, -1, -2)
        immersive(full)
        navShow(!full)
        if (full) {
            box.setPadding(0, 0, 0, 0)
            hero.gravity = Gravity.CENTER_VERTICAL
            hero.background = if (isOcean) OceanScene(t, s.cfg, 0f) else Liquid(t, th.grad, 0f)
            hero.minimumHeight = windowManager.maximumWindowMetrics.bounds.height()
            return
        }

        s.today().forEachIndexed { n, k ->
            val circle = View(this).apply { background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setStroke(dp(2), th.focus); if (k.done) setColor(th.focus) } }
            val chip = row().apply { background = box(th.card, 18).apply { if (k.id == s.linked) setStroke(dp(2), th.focus) }; setPadding(dp(16), 0, dp(16), 0) }
            chip.addView(FrameLayout(this).apply { addView(circle, FrameLayout.LayoutParams(dp(22), dp(22), Gravity.CENTER)); setOnClickListener { s.flip(k.id); changed() } }, at(dp(36), dp(56)))
            chip.addView(cText(k.title, 17f, if (k.done) th.muted else th.ink, 600).apply {
                gravity = Gravity.START or Gravity.CENTER_VERTICAL; setPadding(dp(10), 0, 0, 0); maxLines = 1
                if (k.done) paintFlags = paintFlags or Paint.STRIKE_THRU_TEXT_FLAG
                setOnClickListener { s.linked = k.id; changed() }
                setOnLongClickListener { edit(k); true }
            }, at(0, dp(56), weight = 1f))
            if (k.pdf != 0L) chip.addView(cText("PDF", 12f, th.focus, 900).apply {
                setPadding(dp(8), dp(12), dp(8), dp(12))
                setOnClickListener { startActivity(android.content.Intent(context, Reader::class.java).putExtra("id", k.pdf)) }
            })
            chip.addView(cText(if (k.done) "تم" else if (k.pomos > 0) "${k.pomos} جلسة" else "⋯", 13f, th.muted, 400).apply { setPadding(dp(8), dp(12), 0, dp(12)); setOnClickListener { edit(k) } })
            box.addView(chip, at(-1, dp(56), 24, if (n == 0) 20 else 8))
        }
        box.addView(cText("＋ مهمة جديدة", 15f, th.focus).apply { setPadding(0, dp(14), 0, dp(14)); setOnClickListener { edit(null) } }, at(-1, -2, 24, 4))
    }

    private fun drawSettings() {
        val th = s.look
        applyStatusBar(th.grad[1])
        (box.parent as View).setBackgroundColor(th.bg)
        paintNav(3)
        val settingsHeadFg = if (s.themeId == 1) 0xFFF4F7FF.toInt() else DARK
        box.addView(cText("الإعدادات", 30f, settingsHeadFg, 900).apply {
            background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, th.grad).apply {
                val r = dp(36).toFloat(); cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
            }
            setPadding(0, dp(24), 0, dp(24))
        }, -1, -2)
        fun section(name: String) = column().also {
            it.background = box(th.card, 24)
            it.setPadding(dp(14), dp(12), dp(14), dp(14))
            it.addView(cText(name, 16f, th.focus, 900).apply { gravity = Gravity.START }, -1, -2)
            box.addView(it, at(-1, -2, 16, 12))
        }
        val time = section("المؤقت")
        fun stepper(name: String, value: Int, max: Int, set: (Int) -> Unit) {
            fun key(x: String, dir: Int) = cText(x, 22f, if (s.themeId == 1) 0xFFF4F7FF.toInt() else DARK, 900).apply {
                background = box(th.focus, 22)
                setOnClickListener {
                    val by = if (max == 30 || value < 5 || (dir < 0 && value <= 5)) 1 else 5
                    set((value + dir * by).coerceIn(1, max)); changed()
                }
            }
            val line = row(cText(name, 15f, th.ink))
            line.addView(View(this), at(0, 1, weight = 1f))
            line.addView(key("−", -1), at(dp(44), dp(44)))
            line.addView(cText("$value", 20f, th.ink, 900).apply { setOnClickListener { settings() } }, at(dp(56), -2))
            line.addView(key("+", 1), at(dp(44), dp(44)))
            time.addView(line, at(-1, -2, top = 10))
        }
        stepper("عدد الجولات", s.goal, 30) { s.goal = it }
        stepper("دقائق التركيز", s.focusMin, 180) { s.focusMin = it }
        stepper("الراحة القصيرة", s.breakMin, 180) { s.breakMin = it }
        stepper("الراحة الطويلة", s.longMin, 180) { s.longMin = it }

        val colors = section("الثيم: " + s.theme.name)
        val dots = row()
        dots.gravity = Gravity.CENTER
        THEMES.forEachIndexed { i, x ->
            dots.addView(View(this).apply {
                background = GradientDrawable(GradientDrawable.Orientation.BL_TR, x.grad).apply { shape = GradientDrawable.OVAL; if (i == s.themeId) setStroke(dp(3), -1) }
                contentDescription = x.name
                setOnClickListener {
                    if (s.timer.end > 0) Toast.makeText(context, "أوقف المؤقت أولاً عشان تغيّر اللون", Toast.LENGTH_SHORT).show()
                    else { s.themeId = i; changed() }
                }
            }, at(dp(44), dp(44), 7))
        }
        colors.addView(dots, at(-1, -2, top = 10))

        val stats = section("الإحصاءات")
        stats.addView(cText("${s.minutes(LocalDate.now())} دقيقة اليوم  ·  ${s.streak()} أيام متتالية", 14f, th.ink), at(-1, -2, top = 6))
        stats.addView(Week(), at(-1, dp(130), top = 8))

        val widgets = section("الودجت")
        listOf("إضافة الودجت" to Widget::class.java, "إضافة الودجت المربع" to SquareWidget::class.java).forEach { (label, cls) ->
            widgets.addView(button(0, label, th.line, th.ink, 18, 15f) {
                AppWidgetManager.getInstance(this).requestPinAppWidget(ComponentName(this, cls), null, null)
            }, at(-1, dp(50), top = 8))
        }
    }

    /** خلفية تمتلئ بموج كلما مضى وقت الجولة */
    private inner class Liquid(private val t: Timer, private val colors: IntArray, private val round: Float) : android.graphics.drawable.Drawable() {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        private val tick = Runnable { invalidateSelf() }
        override fun draw(cv: Canvas) {
            val w = bounds.width().toFloat()
            val h = bounds.height().toFloat()
            cv.save()
            cv.clipPath(Path().apply { addRoundRect(0f, 0f, w, h, floatArrayOf(0f, 0f, 0f, 0f, round, round, round, round), Path.Direction.CW) })
            p.color = -1
            p.shader = LinearGradient(0f, h, 0f, 0f, colors[0], colors[1], Shader.TileMode.CLAMP)
            cv.drawRect(0f, 0f, w, h, p)
            p.shader = null
            val gone = (1f - t.remaining(System.currentTimeMillis(), s.cfg).toFloat() / t.dur(s.cfg)).coerceIn(0f, 1f)
            if (gone > 0f) for (k in 0..1) {
                val phase = android.os.SystemClock.uptimeMillis() % 3000 / 3000.0 * 2 * Math.PI
                val wave = Path()
                wave.moveTo(0f, h)
                var x = 0f
                while (x <= w + 12) {
                    wave.lineTo(x, h * (1 - gone) + dp(9) * Math.sin(x / w * 2 * Math.PI * 1.3 + phase + k * 2.4).toFloat())
                    x += 12f
                }
                wave.lineTo(w, h)
                wave.close()
                p.color = 0x1E160A08
                cv.drawPath(wave, p)
            }
            cv.restore()
            if (t.end > 0) scheduleSelf(tick, android.os.SystemClock.uptimeMillis() + 60)
        }
        override fun setAlpha(alpha: Int) {}
        override fun setColorFilter(filter: ColorFilter?) {}
        @Deprecated("Deprecated in Java")
        override fun getOpacity() = PixelFormat.TRANSLUCENT
    }

    private inner class Week : View(this@MainActivity) {
        private val p = Paint(Paint.ANTI_ALIAS_FLAG)
        override fun onDraw(cv: Canvas) {
            val days = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
            val top = days.maxOf { s.minutes(it) }.coerceAtLeast(1)
            val w = width / 7f
            p.textAlign = Paint.Align.CENTER; p.textSize = dp(11).toFloat()
            days.forEachIndexed { i, d ->
                val x = width - (i + 0.5f) * w
                val base = height - dp(20).toFloat()
                val h = (base - dp(20)) * s.minutes(d) / top
                p.color = if (i == 6) s.look.focus else s.look.line
                cv.drawRoundRect(x - w / 4, base - h - dp(4), x + w / 4, base, dp(8).toFloat(), dp(8).toFloat(), p)
                p.color = s.look.muted
                cv.drawText("${s.minutes(d)}", x, base - h - dp(9), p)
                cv.drawText(d.format(DateTimeFormatter.ofPattern("EEEEE", Locale("ar"))), x, height - dp(4).toFloat(), p)
            }
        }
    }

    private fun sheet(title: String, fill: (LinearLayout, AlertDialog) -> Unit) {
        val th = s.look
        val col = column().apply { background = box(th.card, 32); setPadding(dp(20), dp(12), dp(20), dp(20)); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        col.addView(View(this).apply { background = box(th.line, 4) }, at(dp(44), dp(5)).apply { gravity = Gravity.CENTER_HORIZONTAL })
        col.addView(cText(title, 22f, th.ink, 900).apply { gravity = Gravity.START }, at(-1, -2, top = 14))
        val d = AlertDialog.Builder(this).setView(ScrollView(this).apply { addView(col) }).create()
        fill(col, d)
        d.window?.setBackgroundDrawableResource(android.R.color.transparent)
        d.window?.setGravity(Gravity.BOTTOM)
        d.window?.setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE)
        d.show()
    }

    private fun edit(k: Task?) = sheet(if (k == null) "مهمة جديدة" else "تعديل المهمة") { col, d ->
        val th = s.look
        var pdf = k?.pdf ?: 0L
        val input = EditText(this).apply {
            setText(k?.title ?: ""); hint = "وش بتذاكر؟"; typeface = cairo(600); textSize = 17f
            setTextColor(th.ink); setHintTextColor(th.muted); isSingleLine = true
            background = box(th.bg, 18).apply { setStroke(dp(2), th.focus) }
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        col.addView(input, at(-1, -2, top = 14))
        val file = cText("", 15f, th.ink).apply { background = box(th.line, 18); setPadding(dp(14), dp(14), dp(14), dp(14)); maxLines = 1 }
        fun label() { file.text = Pdfs.all(this).find { it.id == pdf }?.let { "📄  " + it.name } ?: "📎  ربط ملف PDF" }
        label()
        file.setOnClickListener {
            sheet("اختر ملف") { list, picker ->
                fun option(name: String, id: Long) = list.addView(cText(name, 15f, if (id == pdf) DARK else th.ink).apply {
                    background = box(if (id == pdf) th.focus else th.line, 18); setPadding(dp(14), dp(14), dp(14), dp(14))
                    setOnClickListener { pdf = id; label(); picker.dismiss() }
                }, at(-1, -2, top = 8))
                option("بدون ملف", 0L)
                Pdfs.all(this).forEach { option(it.subject + " · " + it.name, it.id) }
            }
        }
        col.addView(file, at(-1, -2, top = 10))
        val actions = row()
        actions.addView(button(0, "حفظ", th.focus, DARK, 20, 17f) {
            val name = input.text.toString().trim()
            if (name.isEmpty()) input.error = "اكتب اسم المهمة"
            else {
                if (k == null) s.add(name)
                val id = k?.id ?: s.tasks.last().id
                s.tasks = s.tasks.map { if (it.id == id) it.copy(title = name, pdf = pdf) else it }
                d.dismiss(); changed()
            }
        }, at(0, dp(54), weight = 2f))
        actions.addView(button(0, "إلغاء", th.line, th.ink, 20, 15f) { d.dismiss() }, at(0, dp(54), 8, weight = 1f))
        col.addView(actions, at(-1, -2, top = 18))
        if (k != null) col.addView(cText("حذف المهمة", 14f, 0xFFFF7A7A.toInt()).apply {
            setPadding(0, dp(14), 0, 0)
            setOnClickListener { s.tasks = s.tasks.filter { it.id != k.id }; d.dismiss(); changed() }
        }, at(-1, -2))
    }

    private fun settings() {
        val th = s.look
        val sheet = column().apply { background = box(th.card, 28); setPadding(dp(20), dp(18), dp(20), dp(18)); layoutDirection = View.LAYOUT_DIRECTION_RTL }
        sheet.addView(cText("الإعدادات", 20f, th.ink, 900))
        val fields = listOf("عدد الجولات (الهدف)" to s.goal, "دقائق التركيز" to s.focusMin, "الراحة القصيرة" to s.breakMin, "الراحة الطويلة" to s.longMin).map { (name, value) ->
            val edit = EditText(this).apply {
                inputType = InputType.TYPE_CLASS_NUMBER; setText("$value"); typeface = cairo(900); textSize = 20f
                setTextColor(th.ink); gravity = Gravity.CENTER; background = null
            }
            fun step(dir: Int) {
                val v = edit.text.toString().toIntOrNull() ?: value
                val by = if (name.startsWith("عدد") || v < 5 || (dir < 0 && v <= 5)) 1 else 5
                edit.setText("${(v + dir * by).coerceIn(1, 180)}")
            }
            fun key(x: String, dir: Int) = cText(x, 22f, if (s.themeId == 1) 0xFFF4F7FF.toInt() else DARK, 900).apply { background = box(th.focus, 22); setOnClickListener { step(dir) } }
            val line = row(cText(name, 15f, th.ink))
            line.addView(View(this), at(0, 1, weight = 1f))
            line.addView(key("−", -1), at(dp(44), dp(44)))
            line.addView(edit, at(dp(64), -2))
            line.addView(key("+", 1), at(dp(44), dp(44)))
            sheet.addView(line, at(-1, -2, top = 14))
            edit
        }
        val d = AlertDialog.Builder(this).setView(ScrollView(this).apply { addView(sheet) }).create()
        sheet.addView(button(0, "حفظ", th.focus, DARK, 18, 17f) {
            fun read(i: Int, old: Int) = (fields[i].text.toString().toIntOrNull() ?: old).coerceIn(1, 180)
            s.goal = read(0, s.goal).coerceAtMost(30); s.focusMin = read(1, s.focusMin); s.breakMin = read(2, s.breakMin); s.longMin = read(3, s.longMin)
            d.dismiss(); changed()
        }, at(-1, dp(52), top = 18))
        d.window?.setBackgroundDrawableResource(android.R.color.transparent)
        d.window?.setGravity(Gravity.BOTTOM)
        d.show()
    }
}
