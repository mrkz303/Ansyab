package com.study.dashboard

const val DARK = 0xFF160A08.toInt()

class Theme(val name: String, vararg c: Long) {
    val grad = intArrayOf(c[0].toInt(), c[1].toInt())
    val bg = c[2].toInt(); val card = c[3].toInt(); val line = c[4].toInt()
    val soft = c[5].toInt(); val ink = c[6].toInt()
    val muted = if (name == "محيط") 0xFFB8C9EA.toInt() else 0xFFB5A8A0.toInt()
    val focus = c[0].toInt(); val bg2 = c[2].toInt(); val rest = c[0].toInt()
    fun of(t: Timer) = focus
}

val THEMES = listOf(
    Theme("مرجان", 0xFFFF6B45, 0xFFFF8A5C, 0xFF17120F, 0xFF251D19, 0xFF3A2D27, 0xFFFFD2C4, 0xFFF6E9E2),
    Theme("محيط", 0xFF2F5CA6, 0xFF183872, 0xFF09152F, 0xFF10214D, 0xFF1C4083, 0xFF274E8A, 0xFFF4F7FF),
    Theme("نعناع", 0xFF2FC59A, 0xFF63D9B4, 0xFF0D1613, 0xFF172420, 0xFF263A33, 0xFFC9F2E4, 0xFFE8F5F0),
    Theme("بنفسج", 0xFF9B7BFF, 0xFFB79CFF, 0xFF131019, 0xFF201B2A, 0xFF332C44, 0xFFE2D8FF, 0xFFF0ECF9),
    Theme("ورد", 0xFFFF6B8F, 0xFFFF93AC, 0xFF171013, 0xFF261A1F, 0xFF3B2A31, 0xFFFFD0DB, 0xFFF9E9ED))

/** ليس ضمن الثيمات حتى لا تتشابه الراحة مع التركيز */
val BREAK = Theme("راحة", 0xFFFFC93C, 0xFFFFE08A, 0xFF16120A, 0xFF251F10, 0xFF3A321A, 0xFFFFF0C2, 0xFFFBF5E2)
