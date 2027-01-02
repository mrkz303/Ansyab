package com.study.dashboard

import android.app.*
import android.content.res.ColorStateList
import android.util.SizeF
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.graphics.Paint
import android.os.SystemClock
import android.view.View
import android.widget.RemoteViews
import java.time.LocalDate
import java.time.ZoneId

val Timer.title get() = if (focus) "تركيز" else if (longBreak) "راحة طويلة" else "راحة"
fun clock(ms: Long) = ((ms + 999) / 1000).let { "%02d:%02d".format(it / 60, it % 60) }

open class Widget : AppWidgetProvider() {
    override fun onReceive(c: Context, i: Intent) {
        sync(c)
        val s = Store(c)
        val now = System.currentTimeMillis()
        when (i.action) {
            "toggle" -> s.timer = s.timer.toggle(now, s.cfg)
            "skip" -> s.timer = s.timer.skip(now, s.cfg)
            "reset" -> s.timer = Timer(count = s.timer.count)
            "row" -> {
                val id = i.getLongExtra("id", 0)
                when (i.getStringExtra("op")) { "flip" -> s.flip(id); "star" -> s.star(id); else -> s.linked = id }
            }
        }
        refresh(c)
    }

    companion object {
        fun send(c: Context, a: String, flag: Int = PendingIntent.FLAG_IMMUTABLE): PendingIntent =
            PendingIntent.getBroadcast(c, 0, Intent(c, Widget::class.java).setAction(a), flag or PendingIntent.FLAG_UPDATE_CURRENT)

        fun sync(c: Context) {
            val s = Store(c)
            val now = System.currentTimeMillis()
            val old = s.timer
            if (old.end in 1..now) {
                val t = old.advance(now, s.cfg, s::record)
                s.timer = t
                Notes.alert(c, t)
            }
        }

        fun refresh(c: Context) {
            sync(c)
            val s = Store(c)
            val t = s.timer
            schedule(c, t)
            Notes.ongoing(c, s, t)
            Kustom.send(c, s, t)
            listOf(Widget::class.java to false, SquareWidget::class.java to true).forEach { (cls, sq) ->
                AppWidgetManager.getInstance(c).updateAppWidget(ComponentName(c, cls), RemoteViews(mapOf(
                    SizeF(180f, 100f) to build(c, s, t, 0, sq), SizeF(180f, 240f) to build(c, s, t, 1, sq), SizeF(180f, 300f) to build(c, s, t, 2, sq))))
            }
        }

        private fun build(c: Context, s: Store, t: Timer, level: Int, square: Boolean): RemoteViews {
            val pre = if (square) "q_" else ""
            fun res(n: String) = c.resources.getIdentifier(pre + n, "drawable", c.packageName)
            val v = RemoteViews(c.packageName, if (square) R.layout.widget_square else R.layout.widget)
            val running = t.end > 0
            val rem = t.remaining(System.currentTimeMillis(), s.cfg)
            val th = s.theme
            val i = if (s.themeId == 1) 1 else if (t.focus) s.themeId.coerceIn(0, THEMES.size - 1) else 5
            v.setInt(android.R.id.background, "setBackgroundResource", res("bg$i"))
            v.setInt(R.id.hero, "setBackgroundResource", res("hero$i"))
            listOf(R.id.reset, R.id.skip).forEach { v.setInt(it, "setBackgroundResource", res("soft$i")) }
            v.setInt(R.id.video, "setBackgroundResource", res("cream$i"))
            val ocean = s.themeId == 1
            val labelColor = if (ocean) 0xFFF4F7FF.toInt() else DARK
            fun put(id: Int, text: String, sp: Float, color: Int = labelColor, w: Int = 700) = v.setImageViewBitmap(id, c.label(text, sp, color, w))
            put(R.id.phase, if (t.focus) "وقت التركيز" else "وقت الراحة ☕", 14f)
            val done = s.sessions(LocalDate.now()).coerceAtMost(s.goal)
            put(R.id.goal, if (s.goal <= 10) "○".repeat(s.goal - done) + "●".repeat(done) else "$done من ${s.goal}", 14f)
            v.setProgressBar(R.id.session, 1000, (rem * 1000 / t.dur(s.cfg)).toInt().coerceIn(0, 1000), false)
            v.setViewVisibility(R.id.clock, if (running) View.VISIBLE else View.GONE)
            v.setViewVisibility(R.id.paused, if (running) View.GONE else View.VISIBLE)
            v.setChronometerCountDown(R.id.clock, true)
            v.setChronometer(R.id.clock, SystemClock.elapsedRealtime() + (t.end - System.currentTimeMillis()), null, running)
            put(R.id.paused, clock(rem), if (level == 0) 28f else 42f, w = 900)
            put(R.id.task, s.linkedName ?: "اختر مهمة", 14f)
            put(R.id.go, if (running) "إيقاف" else if (t.left > 0) "استكمال" else "ابدأ", 17f, if (ocean) 0xFF12295E.toInt() else -1, 900)
            put(R.id.vlabel, "القوائم", 14f, if (ocean) 0xFF12295E.toInt() else DARK)
            put(R.id.plabel, "ملف الدراسة", 14f)
            v.setTextColor(R.id.clock, labelColor)
            if (ocean) v.setInt(R.id.toggle, "setBackgroundResource", res("cream1"))
            v.setInt(R.id.pdf, "setBackgroundResource", res("soft$i"))
            v.setOnClickPendingIntent(R.id.pdf, PendingIntent.getActivity(c, 3, Intent(c, Reader::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK), PendingIntent.FLAG_IMMUTABLE))
            v.setImageViewResource(R.id.reset, R.drawable.i_reset)
            v.setImageViewResource(R.id.skip, R.drawable.i_skip)
            listOf(R.id.toggle to "toggle", R.id.skip to "skip", R.id.reset to "reset").forEach { v.setOnClickPendingIntent(it.first, send(c, it.second)) }
            v.setOnClickPendingIntent(R.id.video, PendingIntent.getActivity(c, 2, Intent(c, Video::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK), PendingIntent.FLAG_IMMUTABLE))
            v.setOnClickPendingIntent(R.id.hero, Notes.open(c))
            // كل عنصر يُضبط صراحة لأن النظام قد يعيد استخدام شكل المقاس السابق
            fun show(id: Int, on: Boolean) = v.setViewVisibility(id, if (on) View.VISIBLE else View.GONE)
            v.setTextViewTextSize(R.id.clock, 2, if (level == 0) 28f else 48f)
            show(R.id.head, level > 0)
            show(R.id.task, level > 0)
            show(R.id.list, level == 2)
            show(R.id.foot, true)
            if (level < 2) return v
            val items = RemoteViews.RemoteCollectionItems.Builder().setHasStableIds(true).setViewTypeCount(1)
            s.today().forEach { k ->
                val r = RemoteViews(c.packageName, if (square) R.layout.row_square else R.layout.row)
                r.setColorStateList(R.id.chip, "setBackgroundTintList", ColorStateList.valueOf(th.card))
                r.setImageViewBitmap(R.id.check, c.label(if (k.done) "●" else "○", 20f, th.focus))
                r.setImageViewBitmap(R.id.title, c.label(k.title, 15f, if (k.done) th.muted else th.ink, 600, 170))
                r.setImageViewBitmap(R.id.pomos, c.label(if (k.done) "تم" else if (k.pomos > 0) "${k.pomos} جلسة" else " ", 11f, th.muted, 400))
                listOf(R.id.check to "flip", R.id.title to "link").forEach {
                    r.setOnClickFillInIntent(it.first, Intent().putExtra("id", k.id).putExtra("op", it.second))
                }
                items.addItem(k.id, r)
            }
            v.setRemoteAdapter(R.id.list, items.build())
            v.setPendingIntentTemplate(R.id.list, send(c, "row", PendingIntent.FLAG_MUTABLE))
            return v
        }

        private fun schedule(c: Context, t: Timer) {
            val am = c.getSystemService(AlarmManager::class.java)
            val tick = send(c, "tick")
            val minute = send(c, "min")
            am.cancel(tick)
            am.cancel(minute)
            if (t.end > 0) {
                if (am.canScheduleExactAlarms()) am.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.end, tick)
                else am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, t.end, tick)
                am.set(AlarmManager.RTC, minOf(t.end, System.currentTimeMillis() + 60_000), minute)
            }
            val midnight = LocalDate.now().plusDays(1).atStartOfDay(ZoneId.systemDefault()).toInstant().toEpochMilli()
            am.set(AlarmManager.RTC, midnight, send(c, "day"))
        }
    }
}

/** نفس الودجت بزوايا ممتلئة */
class SquareWidget : Widget()
