package com.example.clockapp

import android.content.Context
import android.graphics.Typeface
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView

class StopwatchPanel(ctx: Context) : LinearLayout(ctx) {
    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            timeText.text = fmt(elapsed())
            handler.postDelayed(this, 30)
        }
    }

    private var running = false
    private var base = 0L          // elapsedRealtime when last started
    private var acc = 0L           // accumulated ms before last start
    private var lastLapTotal = 0L
    private var lapCount = 0

    private val timeText = UI.label(ctx, "00:00.00", 60f)
    private val lapsBox = LinearLayout(ctx)
    private val mainBtn: Button
    private val secBtn: Button

    init {
        orientation = VERTICAL
        setBackgroundColor(UI.BG)
        setPadding(UI.dp(ctx, 20), UI.dp(ctx, 24), UI.dp(ctx, 20), UI.dp(ctx, 8))

        addView(UI.label(ctx, "Stopwatch", 28f, UI.TEXT, true), UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 24)))

        timeText.gravity = Gravity.CENTER
        timeText.typeface = Typeface.MONOSPACE
        timeText.setTextColor(UI.ACCENT)
        addView(timeText, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, UI.dp(ctx, 24), 0, UI.dp(ctx, 24)))

        val btnRow = LinearLayout(ctx)
        secBtn = UI.button(ctx, "Lap", false) { onSecondary() }
        mainBtn = UI.button(ctx, "Start", true) { onMain() }
        btnRow.addView(secBtn, UI.lp(0, UI.dp(ctx, 60), 1f, 0, 0, UI.dp(ctx, 8), 0))
        btnRow.addView(mainBtn, UI.lp(0, UI.dp(ctx, 60), 1f, UI.dp(ctx, 8), 0, 0, 0))
        addView(btnRow, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 16)))

        lapsBox.orientation = VERTICAL
        val sv = ScrollView(ctx)
        sv.addView(lapsBox)
        addView(sv, UI.lp(UI.MATCH, 0, 1f))
        updateButtons()
    }

    private fun elapsed(): Long = acc + (if (running) SystemClock.elapsedRealtime() - base else 0L)

    private fun fmt(ms: Long): String {
        val cs = ms / 10
        val centis = cs % 100
        val sec = (cs / 100) % 60
        val min = (cs / 6000) % 60
        val hr = cs / 360000
        return if (hr > 0) "%d:%02d:%02d.%02d".format(hr, min, sec, centis)
        else "%02d:%02d.%02d".format(min, sec, centis)
    }

    private fun onMain() {
        if (running) {
            acc = elapsed()
            running = false
            handler.removeCallbacks(tick)
            timeText.text = fmt(acc)
        } else {
            base = SystemClock.elapsedRealtime()
            running = true
            handler.removeCallbacks(tick)
            handler.post(tick)
        }
        updateButtons()
    }

    private fun onSecondary() {
        if (running) {
            val total = elapsed()
            lapCount++
            addLapRow(lapCount, total - lastLapTotal, total)
            lastLapTotal = total
        } else {
            acc = 0L
            lastLapTotal = 0L
            lapCount = 0
            lapsBox.removeAllViews()
            timeText.text = fmt(0L)
        }
        updateButtons()
    }

    private fun addLapRow(n: Int, delta: Long, total: Long) {
        val ctx = context
        val row = LinearLayout(ctx)
        row.setPadding(UI.dp(ctx, 8), UI.dp(ctx, 10), UI.dp(ctx, 8), UI.dp(ctx, 10))
        val a = UI.label(ctx, "Lap $n", 16f, UI.SUB)
        val b = UI.label(ctx, fmt(delta), 16f, UI.TEXT)
        val c = UI.label(ctx, fmt(total), 16f, UI.SUB)
        b.typeface = Typeface.MONOSPACE
        c.typeface = Typeface.MONOSPACE
        b.gravity = Gravity.CENTER
        c.gravity = Gravity.END
        row.addView(a, UI.lp(0, UI.WRAP, 1f))
        row.addView(b, UI.lp(0, UI.WRAP, 1.4f))
        row.addView(c, UI.lp(0, UI.WRAP, 1.4f))
        lapsBox.addView(row, 0)   // newest on top
    }

    private fun updateButtons() {
        mainBtn.text = if (running) "Stop" else "Start"
        secBtn.text = if (running) "Lap" else "Reset"
        secBtn.visibility = if (running || elapsed() > 0L) View.VISIBLE else View.INVISIBLE
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        timeText.text = fmt(elapsed())
        if (running) {
            handler.removeCallbacks(tick)
            handler.post(tick)
        }
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}
