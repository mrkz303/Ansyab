package com.study.dashboard

import android.app.Activity
import android.content.Intent
import android.view.Gravity
import android.view.View
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView

class SettingsPage : MainActivity()

/** يضع شريط الأقسام تحت المحتوى */
fun Activity.withNav(content: View, tab: Int): View {
    content.fitsSystemWindows = false
    val bar = LinearLayout(this)
    bar.tag = "nav"
    bar.layoutDirection = View.LAYOUT_DIRECTION_RTL
    val root = LinearLayout(this)
    root.orientation = LinearLayout.VERTICAL
    root.fitsSystemWindows = true
    root.setBackgroundColor(Store(this).look.bg)
    root.addView(content, LinearLayout.LayoutParams(-1, 0, 1f))
    root.addView(bar)
    fillNav(bar, tab)
    return root
}

fun Activity.paintNav(tab: Int) { window.decorView.findViewWithTag<LinearLayout>("nav")?.let { fillNav(it, tab) } }

fun Activity.navShow(on: Boolean) { window.decorView.findViewWithTag<View>("nav")?.visibility = if (on) View.VISIBLE else View.GONE }

private fun Activity.fillNav(bar: LinearLayout, tab: Int) {
    val th = Store(this).look
    val d = resources.displayMetrics.density
    bar.removeAllViews()
    bar.setBackgroundColor(th.card)
    bar.setPadding(0, (8 * d).toInt(), 0, (6 * d).toInt())
    window.navigationBarColor = th.card
    listOf(Triple("المؤقت", R.drawable.n_timer, MainActivity::class.java), Triple("ملفاتي", R.drawable.i_lib, Library::class.java),
        Triple("القوائم", R.drawable.i_list, Video::class.java), Triple("الإعدادات", R.drawable.n_gear, SettingsPage::class.java)
    ).forEachIndexed { i, (name, res, target) ->
        val item = LinearLayout(this)
        item.orientation = LinearLayout.VERTICAL
        item.gravity = Gravity.CENTER_HORIZONTAL
        val icon = ImageView(this)
        icon.setImageResource(res)
        icon.setColorFilter(if (i == tab) { if (Store(this).themeId == 1 && Store(this).timer.focus) 0xFF12295E.toInt() else DARK } else th.muted)
        icon.scaleType = ImageView.ScaleType.CENTER
        if (i == tab) icon.background = android.graphics.drawable.GradientDrawable().apply { setColor(th.focus); cornerRadius = 20 * d }
        val label = TextView(this)
        label.text = name
        label.textSize = 11f
        label.typeface = cairo(if (i == tab) 900 else 600)
        label.setTextColor(if (i == tab) th.ink else th.muted)
        label.gravity = Gravity.CENTER
        item.addView(icon, LinearLayout.LayoutParams((56 * d).toInt(), (32 * d).toInt()))
        item.addView(label)
        item.setOnClickListener {
            if (i != tab) {
                startActivity(Intent(this, target).addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT))
                overridePendingTransition(0, 0)
            }
        }
        bar.addView(item, LinearLayout.LayoutParams(0, -2, 1f))
    }
}
