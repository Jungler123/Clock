package com.example.clockapp

import android.content.Context
import android.content.res.ColorStateList
import android.os.Handler
import android.os.Looper
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.ProgressBar
import android.widget.Toast

class TimerPanel(ctx: Context) : LinearLayout(ctx) {
    companion object {
        private const val IDLE = 0
        private const val RUNNING = 1
        private const val PAUSED = 2
    }

    private val handler = Handler(Looper.getMainLooper())
    private val tick = object : Runnable {
        override fun run() {
            render()
            handler.postDelayed(this, 200)
        }
    }

    private val hp = picker(ctx, 100)
    private val mp = picker(ctx, 60)
    private val sp = picker(ctx, 60)
    private val pickerRow = LinearLayout(ctx)
    private val presetRow = LinearLayout(ctx)
    private val bigText = UI.label(ctx, "00:00:00", 64f)
    private val progress = ProgressBar(ctx, null, android.R.attr.progressBarStyleHorizontal)
    private val mainBtn: Button
    private val secBtn: Button

    private fun picker(ctx: Context, count: Int): NumberPicker {
        val p = NumberPicker(ctx)
        p.minValue = 0
        p.maxValue = count - 1
        p.displayedValues = Array(count) { "%02d".format(it) }
        p.wrapSelectorWheel = true
        return p
    }

    init {
        orientation = VERTICAL
        gravity = Gravity.CENTER_HORIZONTAL
        setBackgroundColor(UI.BG)
        setPadding(UI.dp(ctx, 20), UI.dp(ctx, 24), UI.dp(ctx, 20), UI.dp(ctx, 8))

        addView(UI.label(ctx, "Timer", 28f, UI.TEXT, true), UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 24)))

        pickerRow.gravity = Gravity.CENTER
        pickerRow.addView(hp)
        pickerRow.addView(UI.label(ctx, " h   ", 16f, UI.SUB))
        pickerRow.addView(mp)
        pickerRow.addView(UI.label(ctx, " m   ", 16f, UI.SUB))
        pickerRow.addView(sp)
        pickerRow.addView(UI.label(ctx, " s", 16f, UI.SUB))
        addView(pickerRow, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 16)))

        presetRow.gravity = Gravity.CENTER
        for (m in intArrayOf(1, 5, 10, 15, 30)) {
            presetRow.addView(UI.button(ctx, "${m}m", false) {
                hp.value = 0; mp.value = m; sp.value = 0
            }, UI.lp(0, UI.WRAP, 1f, UI.dp(ctx, 3), 0, UI.dp(ctx, 3), 0))
        }
        addView(presetRow, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 24)))

        bigText.gravity = Gravity.CENTER
        bigText.fontFeatureSettings = "tnum"
        bigText.setTextColor(UI.ACCENT)
        addView(bigText, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, UI.dp(ctx, 40), 0, UI.dp(ctx, 24)))

        progress.max = 1000
        progress.progressTintList = ColorStateList.valueOf(UI.ACCENT)
        addView(progress, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 32)))

        val btnRow = LinearLayout(ctx)
        secBtn = UI.button(ctx, "Cancel", false) { resetTimer() }
        mainBtn = UI.button(ctx, "Start", true) { onMain() }
        btnRow.addView(secBtn, UI.lp(0, UI.dp(ctx, 60), 1f, 0, 0, UI.dp(ctx, 8), 0))
        btnRow.addView(mainBtn, UI.lp(0, UI.dp(ctx, 60), 1f, UI.dp(ctx, 8), 0, 0, 0))
        addView(btnRow, UI.lp(UI.MATCH, UI.WRAP))
        render()
    }

    private fun state(): Int {
        val c = context
        return if (Store.timerPaused(c) > 0L) PAUSED
        else if (Store.timerEnd(c) > System.currentTimeMillis()) RUNNING
        else IDLE
    }

    private fun onMain() {
        val c = context
        when (state()) {
            IDLE -> {
                val total = (hp.value * 3600L + mp.value * 60L + sp.value) * 1000L
                if (total <= 0L) {
                    Toast.makeText(c, "Set a time first", Toast.LENGTH_SHORT).show()
                } else {
                    val end = System.currentTimeMillis() + total
                    Store.setTimer(c, end, total, 0L)
                    Scheduler.scheduleTimer(c, end)
                }
            }
            RUNNING -> {
                val remaining = Store.timerEnd(c) - System.currentTimeMillis()
                Scheduler.cancelTimer(c)
                Store.setTimer(c, 0L, Store.timerTotal(c), remaining.coerceAtLeast(1000L))
            }
            PAUSED -> {
                val end = System.currentTimeMillis() + Store.timerPaused(c)
                Store.setTimer(c, end, Store.timerTotal(c), 0L)
                Scheduler.scheduleTimer(c, end)
            }
        }
        render()
    }

    private fun resetTimer() {
        Scheduler.cancelTimer(context)
        Store.clearTimer(context)
        render()
    }

    private fun fmt(ms: Long): String {
        val s = (ms + 999L) / 1000L
        return "%02d:%02d:%02d".format(s / 3600, (s % 3600) / 60, s % 60)
    }

    private fun render() {
        val c = context
        val st = state()
        val idle = st == IDLE
        pickerRow.visibility = if (idle) View.VISIBLE else View.GONE
        presetRow.visibility = if (idle) View.VISIBLE else View.GONE
        bigText.visibility = if (idle) View.GONE else View.VISIBLE
        progress.visibility = if (idle) View.GONE else View.VISIBLE
        secBtn.visibility = if (idle) View.GONE else View.VISIBLE

        val total = Store.timerTotal(c).coerceAtLeast(1L)
        when (st) {
            IDLE -> mainBtn.text = "Start"
            RUNNING -> {
                val rem = (Store.timerEnd(c) - System.currentTimeMillis()).coerceAtLeast(0L)
                bigText.text = fmt(rem)
                progress.progress = (((total - rem) * 1000L) / total).toInt()
                mainBtn.text = "Pause"
            }
            PAUSED -> {
                val rem = Store.timerPaused(c)
                bigText.text = fmt(rem)
                progress.progress = (((total - rem) * 1000L) / total).toInt()
                mainBtn.text = "Resume"
            }
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        handler.removeCallbacks(tick)
        handler.post(tick)
    }

    override fun onDetachedFromWindow() {
        handler.removeCallbacks(tick)
        super.onDetachedFromWindow()
    }
}
