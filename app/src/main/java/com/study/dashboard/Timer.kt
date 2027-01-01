package com.study.dashboard

data class Cfg(val f: Long, val b: Long, val l: Long)

data class Timer(val focus: Boolean = true, val end: Long = 0, val left: Long = 0, val count: Int = 0) {
    val longBreak get() = !focus && count > 0 && count % 4 == 0
    fun dur(c: Cfg) = if (focus) c.f else if (longBreak) c.l else c.b
    fun remaining(now: Long, c: Cfg) = if (end > 0) (end - now).coerceAtLeast(0) else if (left > 0) left else dur(c)
    /** ينتقل تلقائياً، ويتوقف بعد الراحة الطويلة حتى لا تُحتسب جلسات وأنت غائب */
    fun advance(now: Long, c: Cfg, done: (Long) -> Unit = {}): Timer {
        var t = this
        while (t.end in 1..now) {
            if (t.focus) done(t.end)
            val n = t.copy(focus = !t.focus, count = if (t.focus) t.count + 1 else t.count)
            t = n.copy(end = if (t.longBreak) 0 else t.end + n.dur(c).coerceAtLeast(60_000))
        }
        return t
    }
    fun toggle(now: Long, c: Cfg) =
        if (end > 0) copy(end = 0, left = (end - now).coerceAtLeast(1)) else copy(end = now + remaining(now, c), left = 0)
    fun skip(now: Long, c: Cfg): Timer {
        val n = Timer(!focus, 0, 0, count)
        return if (end > 0) n.copy(end = now + n.dur(c)) else n
    }
}
