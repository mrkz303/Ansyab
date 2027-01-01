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
    val url = EditText(c).apply { hint = "رابط قائمة التشغيل (أو مقطع)"; setText(link) }
    val name = EditText(c).apply { hint = "الاسم" }
    val col = LinearLayout(c).apply { orientation = LinearLayout.VERTICAL; addView(url); addView(name) }
    AlertDialog.Builder(c).setTitle("إضافة قائمة تشغيل").setView(col).setPositiveButton("حفظ") { _, _ ->
        val s = Store(c)
        val ref = ytRef(url.text.toString())
        if (ref == null) Toast.makeText(c, "الرابط غير مفهوم", Toast.LENGTH_LONG).show()
        else s.videos = s.videos + (ref to name.text.toString().ifBlank { "قائمة ${s.videos.size + 1}" }.replace("\n", " ").replace("\t", " "))
        after()
    }.setNegativeButton("إلغاء", null).show()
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
