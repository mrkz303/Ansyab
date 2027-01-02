package com.study.dashboard

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

data class Task(val id: Long, val title: String, val done: Boolean, val day: String, val star: Boolean = false, val pomos: Int = 0, val pdf: Long = 0)

class Store(c: Context) {
    private val p = c.getSharedPreferences("study", Context.MODE_PRIVATE)
    var tasks: List<Task>
        get() = JSONArray(p.getString("tasks", "[]")).let { a ->
            List(a.length()) { a.getJSONObject(it).run { Task(getLong("id"), getString("title"), getBoolean("done"), getString("day"), optBoolean("star"), optInt("pomos"), optLong("pdf")) } }
        }
        set(v) = p.edit().putString("tasks", JSONArray(v.map {
            JSONObject().put("id", it.id).put("title", it.title).put("done", it.done).put("day", it.day).put("star", it.star).put("pomos", it.pomos).put("pdf", it.pdf)
        }).toString()).apply()

    /** مهام اليوم + غير المكتملة من الأيام السابقة */
    fun today(): List<Task> {
        val d = LocalDate.now().toString()
        val l = tasks.filter { !it.done || it.day == d }
        return l.filter { !it.done && it.star } + l.filter { !it.done && !it.star } + l.filter { it.done }
    }
    fun add(title: String) { tasks = tasks + Task(System.currentTimeMillis(), title, false, LocalDate.now().toString()) }
    fun flip(id: Long) { tasks = tasks.map { if (it.id == id) it.copy(done = !it.done, day = LocalDate.now().toString()) else it } }

    var focusMin: Int
        get() = p.getInt("f", 25)
        set(v) = p.edit().putInt("f", v).apply()
    var breakMin: Int
        get() = p.getInt("b", 5)
        set(v) = p.edit().putInt("b", v).apply()
    var linked: Long
        get() = p.getLong("linked", 0)
        set(v) = p.edit().putLong("linked", v).apply()
    var timer: Timer
        get() = Timer(p.getBoolean("focus", true), p.getLong("end", 0), p.getLong("left", 0), p.getInt("count", 0))
        set(t) = p.edit().putBoolean("focus", t.focus).putLong("end", t.end).putLong("left", t.left).putInt("count", t.count).apply()
    val f get() = focusMin * 60_000L
    val b get() = breakMin * 60_000L

    var longMin: Int
        get() = p.getInt("l", 15)
        set(v) = p.edit().putInt("l", v).apply()
    var goal: Int
        get() = p.getInt("goal", 8)
        set(v) = p.edit().putInt("goal", v).apply()
    var themeId: Int
        get() = p.getInt("theme", 0)
        set(v) = p.edit().putInt("theme", v).apply()
    val theme get() = THEMES[themeId.coerceIn(0, THEMES.size - 1)]
    var videos: List<Pair<String, String>>
        get() = p.getString("videos", "")!!.split("\n").filter { "\t" in it }.map { it.substringBefore("\t") to it.substringAfter("\t") }
        set(v) = p.edit().putString("videos", v.joinToString("\n") { it.first + "\t" + it.second }).apply()
    /** تبقى لوحة المحيط موحدة في التركيز والراحة؛ بقية الثيمات تستخدم لوحة الراحة المعتادة. */
    val look get() = if (timer.focus || themeId == 1) theme else BREAK
    val cfg get() = Cfg(f, b, longMin * 60_000L)
    val linkedName get() = tasks.find { it.id == linked }?.title
    fun star(id: Long) { tasks = tasks.map { if (it.id == id) it.copy(star = !it.star) else it } }
    fun sessions(d: LocalDate) = p.getInt("s$d", 0)
    fun minutes(d: LocalDate) = p.getInt("m$d", 0)
    fun record(end: Long) {
        val d = Instant.ofEpochMilli(end).atZone(ZoneId.systemDefault()).toLocalDate()
        p.edit().putInt("s$d", sessions(d) + 1).putInt("m$d", minutes(d) + focusMin).apply()
        tasks = tasks.map { if (it.id == linked) it.copy(pomos = it.pomos + 1) else it }
    }
    fun streak(): Int {
        var d = LocalDate.now()
        if (sessions(d) == 0) d = d.minusDays(1)
        var n = 0
        while (sessions(d) > 0) { n++; d = d.minusDays(1) }
        return n
    }
}
