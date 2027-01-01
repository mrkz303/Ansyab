package com.study.dashboard

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.os.Bundle

object Kustom {
    private fun hex(c: Int) = "#%06X".format(c and 0xFFFFFF)

    fun send(c: Context, s: Store, t: Timer) {
        val all = s.today()
        val open = all.filter { !it.done }
        val cur = open.find { it.id == s.linked } ?: open.firstOrNull()
        val names = arrayOf("phase", "run", "end", "left", "task", "done", "sessions", "bg", "ink", "accent")
        val values = arrayOf(t.title, if (t.end > 0) "1" else "0", "${t.end / 1000}",
            clock(t.remaining(System.currentTimeMillis(), s.cfg)), cur?.title ?: "لا مهام",
            "${all.size - open.size}/${all.size}", "${s.sessions(java.time.LocalDate.now())}/${s.goal}",
            hex(s.look.bg), hex(s.look.ink), hex(s.look.of(t)))
        listOf("org.kustom.lockscreen", "org.kustom.widget").forEach {
            c.sendBroadcast(Intent("org.kustom.action.SEND_VAR").setPackage(it)
                .putExtra("org.kustom.action.EXT_NAME", "study")
                .putExtra("org.kustom.action.VAR_NAME_ARRAY", names)
                .putExtra("org.kustom.action.VAR_VALUE_ARRAY", values))
        }
    }
}

/** ينفذ أمراً من الكستار بدون أي واجهة: studydash://toggle */
class Cmd : Activity() {
    override fun onCreate(state: Bundle?) {
        super.onCreate(state)
        val cmd = intent.data?.host
        val s = Store(this)
        val open = s.today().filter { !it.done }
        val cur = open.find { it.id == s.linked } ?: open.firstOrNull()
        when (cmd) {
            "toggle", "skip", "reset" -> Widget().onReceive(this, Intent(cmd))
            "done" -> if (cur != null) { s.flip(cur.id); s.linked = open.find { it.id != cur.id }?.id ?: 0L }
            "theme" -> s.themeId = (s.themeId + 1) % THEMES.size
            "video" -> startActivity(Intent(this, Video::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
            "pdf" -> startActivity(Intent(this, Reader::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK))
            "next" -> if (cur != null) s.linked = open[(open.indexOf(cur) + 1) % open.size].id
        }
        Widget.refresh(this)
        finish()
    }
}
