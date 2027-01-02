package com.study.dashboard

import android.app.Activity
import android.graphics.drawable.GradientDrawable
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.view.Gravity
import android.widget.Chronometer
import android.widget.TextView
import android.view.ViewGroup
import android.view.WindowInsets
import android.view.WindowInsetsController
import android.view.WindowManager

fun Activity.immersive(on: Boolean) {
    val c = window.insetsController ?: return
    // بدون هذا يترك أندرويد منطقة الكاميرا سوداء في ملء الشاشة
    val attrs = window.attributes
    attrs.layoutInDisplayCutoutMode = if (on) WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
        else WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_DEFAULT
    window.attributes = attrs
    window.setDecorFitsSystemWindows(!on)
    findViewById<ViewGroup>(android.R.id.content).getChildAt(0)?.let {
        it.fitsSystemWindows = !on
        if (on) it.setPadding(0, 0, 0, 0)
        it.requestApplyInsets()
    }
    c.systemBarsBehavior = WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
    if (on) c.hide(WindowInsets.Type.systemBars()) else c.show(WindowInsets.Type.systemBars())
}

/** شاشة كاملة واهتزاز عند تبدّل الفترة */
fun Activity.announce(s: Store, focus: Boolean) {
    val v = TextView(this)
    v.text = if (focus) "🎯\nوقت التركيز" else "☕\nوقت الراحة"
    v.textSize = 44f
    v.typeface = cairo(900)
    v.setTextColor(if (focus && s.themeId == 1) 0xFFF4F7FF.toInt() else DARK)
    v.gravity = Gravity.CENTER
    v.background = GradientDrawable(GradientDrawable.Orientation.BOTTOM_TOP, s.look.grad)
    v.setOnClickListener { (v.parent as? ViewGroup)?.removeView(v) }
    findViewById<ViewGroup>(android.R.id.content).addView(v, ViewGroup.LayoutParams(-1, -1))
    v.alpha = 0f
    v.animate().alpha(1f).setDuration(350).withEndAction {
        v.animate().alpha(0f).setStartDelay(3000).setDuration(500).withEndAction { (v.parent as? ViewGroup)?.removeView(v) }
    }
    getSystemService(Vibrator::class.java).vibrate(VibrationEffect.createWaveform(longArrayOf(0, 350, 150, 350, 150, 600), -1))
}

/** عدّاد يتابع المؤقت حتى لو بدّل المنبّه الفترة */
fun Activity.follow(time: Chronometer) {
    Widget.refresh(this)
    val s = Store(this)
    val t = s.timer
    time.setOnChronometerTickListener(null)
    time.base = SystemClock.elapsedRealtime() + t.remaining(System.currentTimeMillis(), s.cfg)
    if (t.end > 0) time.start() else time.stop()
    time.setOnChronometerTickListener {
        val now = Store(this).timer
        if (now != t || now.end in 1..System.currentTimeMillis()) {
            follow(time)
            val focus = Store(this).timer.focus
            if (focus != t.focus) announce(Store(this), focus)
        }
    }
}
