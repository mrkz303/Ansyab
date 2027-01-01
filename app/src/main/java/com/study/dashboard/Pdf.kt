package com.study.dashboard

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.graphics.*
import android.graphics.drawable.GradientDrawable
import android.graphics.pdf.PdfRenderer
import android.os.*
import android.provider.OpenableColumns
import android.view.*
import android.widget.*
import android.util.LruCache
import android.widget.OverScroller
import android.graphics.drawable.ColorDrawable
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

data class Pdf(val id: Long, val name: String, val subject: String, val page: Int = 0)

object Pdfs {
    fun prefs(c: Context) = c.getSharedPreferences("pdf", 0)
    fun all(c: Context): List<Pdf> = JSONArray(prefs(c).getString("list", "[]")).let { a ->
        List(a.length()) { a.getJSONObject(it).run { Pdf(getLong("id"), getString("n"), getString("s"), optInt("p")) } }
    }
    fun save(c: Context, l: List<Pdf>) = prefs(c).edit().putString("list", JSONArray(l.map {
        JSONObject().put("id", it.id).put("n", it.name).put("s", it.subject).put("p", it.page)
    }).toString()).apply()
    fun put(c: Context, d: Pdf) = save(c, if (all(c).any { it.id == d.id }) all(c).map { if (it.id == d.id) d else it } else all(c) + d)
    fun file(c: Context, id: Long) = File(c.filesDir, "$id.pdf")
}

private fun Activity.dp(v: Int) = (v * resources.displayMetrics.density).toInt()
private fun Activity.txt(t: String, size: Float, color: Int, w: Int = 700) = TextView(this).apply {
    text = t; textSize = size; setTextColor(color); typeface = cairo(w); gravity = Gravity.CENTER_VERTICAL
    setPadding(dp(12), dp(8), dp(12), dp(8))
}
private fun round(color: Int) = GradientDrawable().apply { setColor(color); cornerRadius = 48f }

class Library : Activity() {
    private val watch by lazy { PhaseWatch(this) { draw() } }
    override fun onResume() { super.onResume(); draw(); watch.start() }
    override fun onPause() { super.onPause(); watch.stop() }

    private fun draw() {
        val th = Store(this).look
        window.statusBarColor = th.grad[1]
        window.navigationBarColor = th.bg
        val box = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val head = LinearLayout(this).apply {
            setPadding(dp(16), dp(28), dp(16), dp(28)); gravity = Gravity.CENTER_VERTICAL
            background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, th.grad).apply {
                val r = dp(36).toFloat(); cornerRadii = floatArrayOf(0f, 0f, 0f, 0f, r, r, r, r)
            }
        }
        head.addView(ImageView(this).apply {
            setImageResource(R.drawable.i_back); scaleType = ImageView.ScaleType.CENTER; contentDescription = "رجوع"
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(0x26160A08) }
            setOnClickListener { if (isTaskRoot) startActivity(Intent(this@Library, MainActivity::class.java)); finish() }
        }, LinearLayout.LayoutParams(dp(46), dp(46)))
        head.addView(txt("ملفاتي", 30f, DARK, 900), LinearLayout.LayoutParams(0, -2, 1f))
        head.addView(txt("＋ استيراد", 15f, -1).apply {
            background = round(DARK)
            setOnClickListener { startActivityForResult(Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE).setType("application/pdf"), 1) }
        })
        box.addView(head)
        val all = Pdfs.all(this)
        if (all.isEmpty()) box.addView(txt("استورد أول ملف PDF", 16f, th.muted))
        all.groupBy { it.subject }.forEach { (subject, files) ->
            box.addView(txt(subject, 18f, th.focus, 900).apply { setPadding(dp(24), dp(16), dp(24), dp(4)) })
            files.forEach { d ->
                val card = txt(d.name + "\nصفحة ${d.page + 1}", 15f, th.ink, 600).apply {
                    background = round(th.card); setPadding(dp(18), dp(12), dp(18), dp(12))
                    setOnClickListener { startActivity(Intent(context, Reader::class.java).putExtra("id", d.id)) }
                    setOnLongClickListener { details(d); true }
                }
                box.addView(card, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(16), dp(4), dp(16), dp(4)) })
            }
        }
        if (all.isNotEmpty()) box.addView(txt("اضغط مطوّلاً على الملف لتعديله أو حذفه", 12f, th.muted, 400))
        setContentView(withNav(ScrollView(this).apply { setBackgroundColor(th.bg); addView(box) }, 1))
        window.insetsController?.setSystemBarsAppearance(8, 24)
    }

    @Deprecated("Deprecated in Java")
    override fun onActivityResult(request: Int, result: Int, data: Intent?) {
        val uri = data?.data ?: return
        val id = System.currentTimeMillis()
        var name = "ملف"
        contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { if (it.moveToFirst()) name = it.getString(0).removeSuffix(".pdf") }
        Toast.makeText(this, "جاري الاستيراد…", Toast.LENGTH_SHORT).show()
        Thread {
            try {
                contentResolver.openInputStream(uri)!!.use { i -> Pdfs.file(this, id).outputStream().use { i.copyTo(it) } }
                runOnUiThread { val d = Pdf(id, name, "عام"); Pdfs.put(this, d); draw(); details(d) }
            } catch (e: Exception) {
                Pdfs.file(this, id).delete()
                runOnUiThread { Toast.makeText(this, "تعذر الاستيراد", Toast.LENGTH_LONG).show() }
            }
        }.start()
    }

    private fun details(d: Pdf) {
        if (isFinishing) return
        val name = EditText(this).apply { setText(d.name); hint = "الاسم" }
        val subject = AutoCompleteTextView(this).apply {
            setText(d.subject); hint = "المادة"
            setAdapter(ArrayAdapter(context, android.R.layout.simple_dropdown_item_1line, Pdfs.all(context).map { it.subject }.distinct()))
        }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; addView(name); addView(subject) }
        AlertDialog.Builder(this).setTitle("الملف والمادة").setView(col)
            .setPositiveButton("حفظ") { _, _ ->
                Pdfs.put(this, d.copy(name = name.text.toString().ifBlank { d.name }, subject = subject.text.toString().trim().ifEmpty { "عام" })); draw()
            }
            .setNegativeButton("إلغاء", null)
            .setNeutralButton("حذف") { _, _ ->
                Pdfs.file(this, d.id).delete()
                Pdfs.save(this, Pdfs.all(this).filter { it.id != d.id })
                val s = Store(this); s.tasks = s.tasks.map { if (it.pdf == d.id) it.copy(pdf = 0) else it }
                draw()
            }.show()
    }
}

class Zoom(c: Context, private val flip: (Int) -> Unit, private val tap: () -> Unit) : View(c) {
    private var bmp: Bitmap? = null
    private val m = Matrix()
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private var zoom = 1f
    private var px = 0f
    private var py = 0f

    fun set(b: Bitmap) { bmp = b; zoom = 1f; px = 0f; py = 0f; invalidate() }

    private fun zoomTo(n: Float, fx: Float, fy: Float) {
        val z = n.coerceIn(1f, 5f)
        px = fx - (fx - px) * z / zoom
        py = fy - (fy - py) * z / zoom
        zoom = z
        invalidate()
    }

    private val pinch = ScaleGestureDetector(c, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(d: ScaleGestureDetector): Boolean { zoomTo(zoom * d.scaleFactor, d.focusX, d.focusY); return true }
    })
    private val taps = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDown(e: MotionEvent) = true
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean { tap(); return true }
        override fun onDoubleTap(e: MotionEvent): Boolean { zoomTo(if (zoom > 1f) 1f else 2.5f, e.x, e.y); return true }
    })

    private var lx = 0f
    private var ly = 0f
    private var sx = 0f
    private var sy = 0f
    private var multi = false

    override fun onTouchEvent(e: MotionEvent): Boolean {
        pinch.onTouchEvent(e)
        taps.onTouchEvent(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_DOWN -> { sx = e.x; sy = e.y; lx = e.x; ly = e.y; multi = false }
            MotionEvent.ACTION_POINTER_DOWN, MotionEvent.ACTION_POINTER_UP -> multi = true
            MotionEvent.ACTION_MOVE -> {
                if (!multi) { px += e.x - lx; py += e.y - ly; invalidate() }
                lx = e.x; ly = e.y
            }
            MotionEvent.ACTION_UP -> {
                val dx = e.x - sx
                if (!multi && zoom == 1f && Math.abs(dx) > width / 4 && Math.abs(dx) > 2 * Math.abs(e.y - sy)) flip(if (dx < 0) 1 else -1)
            }
        }
        return true
    }

    override fun onDraw(cv: Canvas) {
        val b = bmp ?: return
        val s = zoom * width / b.width
        val w = b.width * s
        val h = b.height * s
        px = if (w <= width) (width - w) / 2 else px.coerceIn(width - w, 0f)
        py = if (h <= height) (height - h) / 2 else py.coerceIn(height - h, 0f)
        m.setScale(s, s)
        m.postTranslate(px, py)
        cv.drawBitmap(b, m, paint)
    }
}

/** صفحات متتالية بتكبير وسحب حيّ */
class Strip(
    c: Context, private val ratios: FloatArray, private val cache: LruCache<Int, Bitmap>,
    private val need: (Int) -> Unit, private val moved: (Int) -> Unit, private val tap: () -> Unit
) : View(c) {
    private val gap = 8 * resources.displayMetrics.density
    private val tops = FloatArray(ratios.size)
    private var total = 0f
    private var zoom = 1f
    private var ox = 0f
    private var oy = 0f
    private var lx = 0f
    private var ly = 0f
    private var multi = false
    private var current = 0
    private val paint = Paint(Paint.FILTER_BITMAP_FLAG)
    private val white = Paint().apply { color = -1 }
    private val rect = RectF()
    private val scroller = OverScroller(c)
    private var tracker: VelocityTracker? = null

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        var y = 0f
        for (i in ratios.indices) { tops[i] = y; y += ratios[i] * w + gap }
        total = y - gap
        oy = tops[current] * zoom
    }

    fun jump(i: Int) {
        current = i
        if (width > 0) { scroller.forceFinished(true); oy = tops[i] * zoom; invalidate() }
    }

    private fun maxX() = maxOf(0f, width * zoom - width)
    private fun maxY() = maxOf(0f, total * zoom - height)

    private fun zoomTo(n: Float, fx: Float, fy: Float) {
        val z = n.coerceIn(1f, 4f)
        ox = (ox + fx) * z / zoom - fx
        oy = (oy + fy) * z / zoom - fy
        zoom = z
        invalidate()
    }

    private val pinch = ScaleGestureDetector(c, object : ScaleGestureDetector.SimpleOnScaleGestureListener() {
        override fun onScale(detector: ScaleGestureDetector): Boolean { zoomTo(zoom * detector.scaleFactor, detector.focusX, detector.focusY); return true }
    })
    private val taps = GestureDetector(c, object : GestureDetector.SimpleOnGestureListener() {
        override fun onDoubleTap(e: MotionEvent): Boolean { zoomTo(if (zoom > 1f) 1f else 2.2f, e.x, e.y); return true }
        override fun onSingleTapConfirmed(e: MotionEvent): Boolean { tap(); return true }
    })

    override fun onTouchEvent(e: MotionEvent): Boolean {
        pinch.onTouchEvent(e)
        taps.onTouchEvent(e)
        val skip = if (e.actionMasked == MotionEvent.ACTION_POINTER_UP) e.actionIndex else -1
        var fx = 0f
        var fy = 0f
        var n = 0
        for (i in 0 until e.pointerCount) if (i != skip) { fx += e.getX(i); fy += e.getY(i); n++ }
        fx /= n
        fy /= n
        if (e.actionMasked == MotionEvent.ACTION_DOWN) { scroller.forceFinished(true); tracker = VelocityTracker.obtain(); multi = false }
        tracker?.addMovement(e)
        when (e.actionMasked) {
            MotionEvent.ACTION_POINTER_DOWN -> multi = true
            MotionEvent.ACTION_MOVE -> { ox = (ox - (fx - lx)).coerceIn(0f, maxX()); oy = (oy - (fy - ly)).coerceIn(0f, maxY()); invalidate() }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                val t = tracker
                if (t != null && !multi && e.actionMasked == MotionEvent.ACTION_UP) {
                    t.computeCurrentVelocity(1000)
                    scroller.fling(ox.toInt(), oy.toInt(), -t.xVelocity.toInt(), -t.yVelocity.toInt(), 0, maxX().toInt(), 0, maxY().toInt())
                    postInvalidateOnAnimation()
                }
                t?.recycle()
                tracker = null
            }
        }
        lx = fx
        ly = fy
        return true
    }

    override fun computeScroll() {
        if (scroller.computeScrollOffset()) { ox = scroller.currX.toFloat(); oy = scroller.currY.toFloat(); postInvalidateOnAnimation() }
    }

    override fun onDraw(cv: Canvas) {
        ox = ox.coerceIn(0f, maxX())
        oy = oy.coerceIn(0f, maxY())
        var first = -1
        for (i in ratios.indices) {
            val t = tops[i] * zoom - oy
            val b = t + ratios[i] * width * zoom
            if (b < 0) continue
            if (t > height) break
            if (first < 0 && (t + b) / 2 >= 0) first = i
            rect.set(-ox, t, width * zoom - ox, b)
            val bmp = cache.get(i)
            if (bmp != null) cv.drawBitmap(bmp, null, rect, paint) else { cv.drawRect(rect, white); need(i) }
        }
        if (first >= 0 && first != current) { current = first; post { moved(first) } }
    }
}

class Reader : Activity() {
    private var renderer: PdfRenderer? = null
    private val worker = Executors.newSingleThreadExecutor()
    private val cache = object : LruCache<Int, Bitmap>((Runtime.getRuntime().maxMemory() / 4096).toInt()) {
        override fun sizeOf(key: Int, value: Bitmap) = value.byteCount / 1024
    }
    private val loading = HashSet<Int>()
    private var strip: Strip? = null
    private lateinit var doc: Pdf
    private lateinit var holder: FrameLayout
    private lateinit var zoom: Zoom
    private lateinit var top: LinearLayout
    private lateinit var bar: LinearLayout
    private lateinit var number: TextView
    private lateinit var time: Chronometer
    private lateinit var mode: ImageView
    @Volatile private var page = 0
    private var count = 0
    private var ratios = FloatArray(0)
    private var vertical = false
    private var full = false
    private var used: Theme? = null
    private val watch by lazy { PhaseWatch(this) { recreate() } }
    override fun onPause() { super.onPause(); watch.stop() }

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val s = Store(this)
        val id = intent.getLongExtra("id", s.tasks.find { it.id == s.linked }?.pdf?.takeIf { it != 0L } ?: Pdfs.prefs(this).getLong("last", 0))
        val found = Pdfs.all(this).find { it.id == id }
        if (found == null) { startActivity(Intent(this, Library::class.java)); finish(); return }
        doc = found
        try {
            val r = PdfRenderer(ParcelFileDescriptor.open(Pdfs.file(this, id), ParcelFileDescriptor.MODE_READ_ONLY))
            renderer = r
            count = r.pageCount
            ratios = FloatArray(count) { val pg = r.openPage(it); val x = pg.height.toFloat() / pg.width; pg.close(); x }
        } catch (e: Exception) {
            Toast.makeText(this, "الملف تالف أو محمي بكلمة مرور", Toast.LENGTH_LONG).show(); finish(); return
        }
        Pdfs.prefs(this).edit().putLong("last", id).apply()
        page = doc.page.coerceIn(0, count - 1)
        vertical = Pdfs.prefs(this).getBoolean("vertical", false)
        val th = s.look
        window.statusBarColor = th.bg
        window.navigationBarColor = th.bg
        used = th
        fun icon(res: Int, name: String, click: () -> Unit) = ImageView(this).apply {
            setImageResource(res); setColorFilter(th.ink); scaleType = ImageView.ScaleType.CENTER; contentDescription = name
            background = GradientDrawable().apply { shape = GradientDrawable.OVAL; setColor(th.line) }
            setOnClickListener { click() }
        }
        fun LinearLayout.put(v: View) = addView(v, LinearLayout.LayoutParams(dp(46), dp(46)).apply { setMargins(dp(3), 0, dp(3), 0) })

        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL; setBackgroundColor(th.bg); fitsSystemWindows = true }
        top = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; setPadding(dp(10), dp(10), dp(10), dp(10)) }
        top.put(icon(R.drawable.i_back, "رجوع") { finish() })
        top.addView(txt(doc.name, 15f, th.ink, 900).apply { maxLines = 1 }, LinearLayout.LayoutParams(0, -2, 1f))
        time = Chronometer(this).apply { isCountDown = true; textSize = 16f; setTextColor(DARK); typeface = cairo(900); background = round(th.focus); setPadding(dp(12), dp(6), dp(12), dp(6)) }
        top.addView(time)
        top.put(icon(R.drawable.i_lib, "المكتبة") { startActivity(Intent(this, Library::class.java)); finish() })
        col.addView(top)
        holder = FrameLayout(this)
        col.addView(holder, LinearLayout.LayoutParams(-1, 0, 1f))
        bar = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL; background = round(th.card); setPadding(dp(8), dp(8), dp(8), dp(8)) }
        bar.put(icon(R.drawable.i_right, "السابق") { go(page - 1) })
        number = txt("", 16f, th.ink, 900).apply { gravity = Gravity.CENTER; setOnClickListener { jump() } }
        bar.addView(number, LinearLayout.LayoutParams(0, -2, 1f))
        bar.put(icon(R.drawable.i_left, "التالي") { go(page + 1) })
        mode = icon(R.drawable.i_vertical, "تصفح عمودي") {
            vertical = !vertical
            Pdfs.prefs(this).edit().putBoolean("vertical", vertical).apply()
            applyMode()
        }
        bar.put(mode)
        bar.put(icon(R.drawable.i_full, "ملء الشاشة") { setFull(true) })
        col.addView(bar, LinearLayout.LayoutParams(-1, -2).apply { setMargins(dp(12), dp(8), dp(12), dp(10)) })
        setContentView(col)
        zoom = Zoom(this, { go(page + it) }, { setFull(!full) })
        applyMode()
    }

    private fun render(i: Int, width: Int): Bitmap? = try {
        val p = renderer!!.openPage(i)
        var w = width
        if (w * ratios[i] > 4000) w = (4000 / ratios[i]).toInt()
        val b = Bitmap.createBitmap(w.coerceAtLeast(1), (w * ratios[i]).toInt().coerceAtLeast(1), Bitmap.Config.ARGB_8888)
        b.eraseColor(-1)
        p.render(b, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
        p.close()
        b
    } catch (e: Exception) { null }

    private fun applyMode() {
        val th = Store(this).look
        holder.removeAllViews()
        strip = null
        (mode.background as GradientDrawable).setColor(if (vertical) th.focus else th.line)
        mode.setColorFilter(if (vertical) DARK else th.ink)
        if (vertical) {
            val v = Strip(this, ratios, cache, ::load, { p -> page = p; update() }, { setFull(!full) })
            strip = v
            holder.addView(v)
        } else holder.addView(zoom)
        go(page)
    }

    private fun load(i: Int) {
        if (!loading.add(i)) return
        val width = minOf(resources.displayMetrics.widthPixels * 3 / 2, 1600)
        worker.execute {
            val b = render(i, width)
            runOnUiThread { loading.remove(i); if (b != null) { cache.put(i, b); strip?.invalidate() } }
        }
    }

    private fun go(n: Int) {
        page = n.coerceIn(0, count - 1)
        update()
        val v = strip
        if (v != null) { v.jump(page); return }
        val target = page
        val width = minOf(resources.displayMetrics.widthPixels * 2, 2200)
        worker.execute {
            if (target != page) return@execute
            val b = render(target, width) ?: return@execute
            runOnUiThread { if (target == page && !vertical) zoom.set(b) }
        }
    }

    private fun update() {
        number.text = "${page + 1} / $count"
        doc = doc.copy(page = page)
        if (Pdfs.all(this).any { it.id == doc.id }) Pdfs.put(this, doc)
    }

    private fun setFull(on: Boolean) {
        full = on
        top.visibility = if (on) View.GONE else View.VISIBLE
        bar.visibility = top.visibility
        immersive(on)
    }

    private fun jump() {
        val input = EditText(this).apply { inputType = android.text.InputType.TYPE_CLASS_NUMBER; hint = "رقم الصفحة" }
        AlertDialog.Builder(this).setTitle("اذهب إلى صفحة").setView(input)
            .setPositiveButton("اذهب") { _, _ -> input.text.toString().toIntOrNull()?.let { go(it - 1) } }.show()
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (full) setFull(false) else finish() }
    override fun onWindowFocusChanged(focused: Boolean) { super.onWindowFocusChanged(focused); if (focused && full) immersive(true) }

    override fun onResume() {
        super.onResume()
        if (renderer == null) return
        if (Store(this).look != used) { recreate(); return }
        watch.start()
        follow(time)
    }

    override fun onDestroy() { worker.execute { renderer?.close() }; worker.shutdown(); super.onDestroy() }
}
