package com.study.dashboard

import android.content.Context
import android.graphics.*
import android.text.TextPaint
import android.text.TextUtils

private val faces = HashMap<Int, Typeface>()
fun Context.cairo(w: Int): Typeface = faces.getOrPut(w) { Typeface.Builder(assets, "cairo.ttf").setFontVariationSettings("'wght' $w").build() }

/** الودجت لا يقبل خطاً مخصصاً، فنرسم النص صورة */
fun Context.label(text: String, sp: Float, color: Int, w: Int = 700, max: Int = 220): Bitmap {
    val d = resources.displayMetrics.density
    val p = TextPaint(Paint.ANTI_ALIAS_FLAG)
    p.typeface = cairo(w); p.textSize = sp * d; p.color = color
    val t = TextUtils.ellipsize(text, p, max * d, TextUtils.TruncateAt.END).toString()
    val f = p.fontMetricsInt
    val b = Bitmap.createBitmap(p.measureText(t).toInt() + 2, f.descent - f.ascent, Bitmap.Config.ARGB_8888)
    Canvas(b).drawText(t, 1f, -f.ascent.toFloat(), p)
    return b
}
