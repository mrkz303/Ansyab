package com.study.dashboard

import android.app.Activity
import android.app.AlertDialog
import java.net.URL
import java.util.concurrent.Executors
import org.json.JSONArray
import org.json.JSONObject
import android.content.Intent
import android.content.pm.ActivityInfo
import android.graphics.Color
import android.os.Bundle
import android.os.SystemClock
import android.view.*
import android.webkit.*
import android.widget.*

fun ytRef(text: String): String? =
    Regex("[?&]list=((?!RD)[A-Za-z0-9_-]+)").find(text)?.let { "list:" + it.groupValues[1] }
        ?: Regex("(?:v=|youtu\\.be/|shorts/|live/|embed/)([A-Za-z0-9_-]{11})").find(text)?.groupValues?.get(1)

fun askLink(c: Activity, link: String, after: () -> Unit) {
    val s = Store(c)
    val th = s.look
    fun px(v: Int) = (v * c.resources.displayMetrics.density).toInt()
    fun round(color: Int, r: Int) = android.graphics.drawable.GradientDrawable().apply { setColor(color); cornerRadius = px(r).toFloat() }
    fun at(w: Int, h: Int, top: Int = 0, weight: Float = 0f) = LinearLayout.LayoutParams(w, h, weight).apply { topMargin = px(top) }
    fun label(x: String, size: Float, color: Int, w: Int = 700) = TextView(c).apply {
        text = x; textSize = size; setTextColor(color); typeface = c.cairo(w); gravity = Gravity.CENTER
    }
    fun field(h: String) = EditText(c).apply {
        hint = h; typeface = c.cairo(600); textSize = 16f; setTextColor(th.ink); setHintTextColor(th.muted); isSingleLine = true
        background = round(th.bg, 18).apply { setStroke(px(2), th.focus) }
        setPadding(px(16), px(14), px(16), px(14))
    }
    val col = LinearLayout(c).apply {
        orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL
        background = round(th.card, 32); setPadding(px(20), px(12), px(20), px(20))
    }
    col.addView(View(c).apply { background = round(th.line, 4) }, at(px(44), px(5)).apply { gravity = Gravity.CENTER_HORIZONTAL })
    col.addView(label("قائمة تشغيل جديدة", 22f, th.ink, 900).apply { gravity = Gravity.START }, at(-1, -2, 14))
    col.addView(label("من يوتيوب: مشاركة ← نسخ الرابط", 13f, th.muted).apply { gravity = Gravity.START }, at(-1, -2))
    val url = field("رابط القائمة أو المقطع").apply { setText(link); textDirection = View.TEXT_DIRECTION_LTR }
    col.addView(url, at(-1, -2, 14))
    col.addView(label("📋  لصق الرابط", 14f, th.focus, 900).apply {
        setPadding(0, px(10), 0, px(10))
        setOnClickListener {
            val clip = c.getSystemService(android.content.ClipboardManager::class.java).primaryClip
            if (clip != null && clip.itemCount > 0) url.setText(clip.getItemAt(0).coerceToText(c))
        }
    }, at(-1, -2))
    val name = field("اسم القائمة، مثل: فيز 201")
    col.addView(name, at(-1, -2))
    val dialog = AlertDialog.Builder(c).setView(ScrollView(c).apply { addView(col) }).create()
    val actions = LinearLayout(c)
    actions.addView(label("حفظ", 17f, DARK, 900).apply {
        background = round(th.focus, 20)
        setOnClickListener {
            val ref = ytRef(url.text.toString())
            if (ref == null) url.error = "الرابط غير مفهوم"
            else {
                val title = name.text.toString().ifBlank { "قائمة ${s.videos.size + 1}" }.replace("\n", " ").replace("\t", " ")
                s.videos = s.videos + (ref to title)
                dialog.dismiss()
                after()
            }
        }
    }, at(0, px(54), weight = 2f))
    actions.addView(label("إلغاء", 15f, th.ink).apply {
        background = round(th.line, 20)
        setOnClickListener { dialog.dismiss() }
    }, at(0, px(54), weight = 1f).apply { marginStart = px(8) })
    col.addView(actions, at(-1, -2, 18))
    dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)
    dialog.window?.setGravity(Gravity.BOTTOM)
    dialog.show()
}

/** مشغل يظهر فوق شاشة القفل، يعرض مقاطعك فقط */
class Video : Activity() {
    private lateinit var web: WebView
    private lateinit var root: FrameLayout
    private lateinit var time: Chronometer
    private var full: View? = null
    private lateinit var bar: LinearLayout
    private lateinit var play: ImageView
    private var themeShown = 0
    private val pool = Executors.newFixedThreadPool(4)
    private var callback: WebChromeClient.CustomViewCallback? = null

    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
        val s = Store(this)
        root = FrameLayout(this).apply { setBackgroundColor(Color.BLACK); fitsSystemWindows = true }
        val col = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL; layoutDirection = View.LAYOUT_DIRECTION_RTL }
        val th0 = s.look
        fun button(t: String, click: () -> Unit) = TextView(this).apply {
            text = t; typeface = cairo(700); textSize = 14f; setTextColor(DARK); gravity = Gravity.CENTER
            setPadding(36, 18, 36, 18)
            background = android.graphics.drawable.GradientDrawable().apply { setColor(th0.soft); cornerRadius = 48f }
            setOnClickListener { click() }
        }
        time = Chronometer(this).apply { textSize = 24f; setTextColor(Color.WHITE); typeface = cairo(900); gravity = Gravity.CENTER; isCountDown = true }
        val px = resources.displayMetrics.density
        val side = (44 * px).toInt()
        bar = LinearLayout(this).apply {
            gravity = Gravity.CENTER_VERTICAL; setBackgroundColor(th0.focus)
            setPadding((14 * px).toInt(), (8 * px).toInt(), (14 * px).toInt(), (6 * px).toInt())
        }
        fun icon(res: Int, name: String, click: () -> Unit) = ImageView(this).apply {
            setImageResource(res); scaleType = ImageView.ScaleType.CENTER; contentDescription = name
            background = android.graphics.drawable.GradientDrawable().apply { shape = android.graphics.drawable.GradientDrawable.OVAL; setColor(0x26160A08) }
            setOnClickListener { click() }
        }
        time.setTextColor(DARK)
        play = icon(R.drawable.i_play, "تشغيل أو إيقاف المؤقت") { Widget().onReceive(this, Intent("toggle")); clock() }
        bar.addView(icon(R.drawable.i_back, "رجوع للمؤقت") { startActivity(Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT)) }, LinearLayout.LayoutParams(side, side))
        bar.addView(time, LinearLayout.LayoutParams(0, -2, 1f))
        bar.addView(play, LinearLayout.LayoutParams(side, side))
        bar.addView(icon(R.drawable.i_full, "ملء الشاشة") { bar.visibility = View.GONE; immersive(true); navShow(false) }, LinearLayout.LayoutParams(side, side).apply { marginStart = (10 * px).toInt() })
        col.addView(bar)
        web = WebView(this)
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.settings.mediaPlaybackRequiresUserGesture = false
        web.setBackgroundColor(Color.BLACK)
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest) = request.isForMainFrame
        }
        web.webChromeClient = object : WebChromeClient() {
            override fun onShowCustomView(view: View, cb: CustomViewCallback) {
                full = view; callback = cb; root.addView(view)
                requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                immersive(true)
                navShow(false)
            }
            override fun onHideCustomView() = leaveFull()
        }
        col.addView(web, LinearLayout.LayoutParams(-1, 0, 1f))
        root.addView(col)
        setContentView(withNav(root, 2))
        themeShown = s.themeId
        window.statusBarColor = th0.focus
        window.insetsController?.setSystemBarsAppearance(8, 24)
        clock()
        val css = css(s.look)
        web.addJavascriptInterface(Bridge(), "App")
        web.loadDataWithBaseURL("https://$packageName", assets.open("lists.html").reader().readText().replace("/*THEME*/", css).replace("/*FONT*/", "@font-face{font-family:Cairo;src:url(data:font/ttf;base64," + android.util.Base64.encodeToString(assets.open("cairo.ttf").readBytes(), android.util.Base64.NO_WRAP) + ");font-weight:200 1000}"), "text/html", "utf-8", null)
    }


    private fun clock() {
        follow(time)
        play.setImageResource(if (Store(this).timer.end > 0) R.drawable.i_pause else R.drawable.i_play)
    }

    private val watch by lazy { PhaseWatch(this) { retheme() } }

    private fun css(th: Theme): String {
        fun hex(c: Int) = "#%06X".format(c and 0xFFFFFF)
        return "--bg:${hex(th.bg)};--card:${hex(th.card)};--line:${hex(th.line)};--ink:${hex(th.ink)};--muted:${hex(th.muted)};--accent:${hex(th.focus)}"
    }

    private fun retheme() {
        val th = Store(this).look
        bar.setBackgroundColor(th.focus)
        window.statusBarColor = th.focus
        paintNav(2)
        js("document.documentElement.style.cssText='" + css(th) + "'")
    }

    private fun js(code: String) = web.evaluateJavascript(code, null)

    private inner class Bridge {
        @JavascriptInterface fun lists(): String = JSONArray(Store(this@Video).videos.map { JSONArray().put(it.first).put(it.second) }).toString()
        @JavascriptInterface fun add() = runOnUiThread { askLink(this@Video, "") { js("sync()") } }
        @JavascriptInterface fun title(id: String) {
            if (!Regex("[A-Za-z0-9_-]{11}").matches(id)) return
            pool.execute {
                try {
                    val t = JSONObject(URL("https://www.youtube.com/oembed?format=json&url=https://youtu.be/$id").readText()).getString("title")
                    runOnUiThread { js("setTitle('$id'," + JSONObject.quote(t) + ")") }
                } catch (e: Exception) {}
            }
        }
        @JavascriptInterface fun remove(i: Int) = runOnUiThread {
            AlertDialog.Builder(this@Video).setTitle("حذف القائمة؟").setPositiveButton("حذف") { _, _ ->
                val s = Store(this@Video)
                s.videos = s.videos.filterIndexed { n, _ -> n != i }
                js("sync()")
            }.setNegativeButton("إلغاء", null).show()
        }
    }

    private fun leaveFull() {
        val v = full ?: return
        full = null
        root.removeView(v)
        callback?.onCustomViewHidden()
        requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        immersive(bar.visibility == View.GONE)
        navShow(bar.visibility != View.GONE)
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() { if (full != null) leaveFull() else if (bar.visibility == View.GONE) { bar.visibility = View.VISIBLE; immersive(false); navShow(true) } else web.evaluateJavascript("back()") { if (it != "true") finish() } }
    override fun onPause() { super.onPause(); watch.stop(); web.onPause() }
    override fun onResume() { super.onResume(); web.onResume(); clock(); retheme(); watch.start(); js("window.sync&&sync()") }
    override fun onDestroy() { web.destroy(); super.onDestroy() }
}
