package com.study.dashboard

import android.app.Activity

/** يعيد تلوين الشاشة المفتوحة لما تبدأ الراحة أو تنتهي */
class PhaseWatch(private val a: Activity, private val onChange: () -> Unit) : Runnable {
    private var last: Theme? = null
    fun start() {
        stop()
        last = Store(a).look
        a.window.decorView.postDelayed(this, 1000)
    }
    fun stop() { a.window.decorView.removeCallbacks(this) }
    override fun run() {
        val now = Store(a).look
        val changed = now != last
        last = now
        a.window.decorView.postDelayed(this, 1000)
        if (changed) onChange()
    }
}
