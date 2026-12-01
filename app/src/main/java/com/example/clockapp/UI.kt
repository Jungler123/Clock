package com.example.clockapp

import android.content.Context
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

object UI {
    val BG = Color.parseColor("#121212")
    val CARD = Color.parseColor("#1F1F1F")
    val ACCENT = Color.parseColor("#FF9800")
    val TEXT = Color.WHITE
    val SUB = Color.parseColor("#9E9E9E")

    const val MATCH = ViewGroup.LayoutParams.MATCH_PARENT
    const val WRAP = ViewGroup.LayoutParams.WRAP_CONTENT
    val DIALOG = android.R.style.Theme_Material_Dialog_Alert

    fun dp(c: Context, v: Int): Int = (v * c.resources.displayMetrics.density + 0.5f).toInt()

    fun rounded(c: Context, color: Int, radiusDp: Int = 16): GradientDrawable {
        val d = GradientDrawable()
        d.setColor(color)
        d.cornerRadius = dp(c, radiusDp).toFloat()
        return d
    }

    fun lp(w: Int, h: Int, weight: Float = 0f, l: Int = 0, t: Int = 0, r: Int = 0, b: Int = 0): LinearLayout.LayoutParams {
        val p = LinearLayout.LayoutParams(w, h, weight)
        p.setMargins(l, t, r, b)
        return p
    }

    fun label(c: Context, s: String, sp: Float = 16f, color: Int = TEXT, bold: Boolean = false): TextView {
        val t = TextView(c)
        t.text = s
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, sp)
        t.setTextColor(color)
        if (bold) t.setTypeface(t.typeface, Typeface.BOLD)
        return t
    }

    fun button(c: Context, s: String, filled: Boolean = false, onClick: () -> Unit): Button {
        val b = Button(c)
        b.text = s
        b.isAllCaps = false
        b.setTextColor(if (filled) Color.BLACK else TEXT)
        b.background = rounded(c, if (filled) ACCENT else CARD, 24)
        b.setOnClickListener { onClick() }
        return b
    }

    fun fmtTime(h: Int, m: Int, is24: Boolean): String {
        if (is24) return "%02d:%02d".format(h, m)
        val hh = if (h % 12 == 0) 12 else h % 12
        return "%d:%02d %s".format(hh, m, if (h < 12) "AM" else "PM")
    }

    fun untilText(ms: Long): String {
        val totalMin = (ms / 60000L).coerceAtLeast(0L)
        val d = totalMin / 1440
        val h = (totalMin % 1440) / 60
        val m = totalMin % 60
        val parts = mutableListOf<String>()
        if (d > 0) parts.add("$d d")
        if (h > 0) parts.add("$h h")
        parts.add("$m min")
        return parts.joinToString(" ")
    }
}
