package com.example.clockapp

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.view.WindowManager
import android.widget.LinearLayout
import android.widget.TextClock

class RingActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setShowWhenLocked(true)
        setTurnScreenOn(true)
        window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)

        val kind = intent.getStringExtra("kind") ?: "alarm"
        val id = intent.getIntExtra("id", 0)
        val label = Store.loadAlarms(this).find { it.id == id }?.label ?: ""

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.gravity = Gravity.CENTER
        root.setBackgroundColor(UI.BG)
        root.setPadding(UI.dp(this, 24), UI.dp(this, 24), UI.dp(this, 24), UI.dp(this, 24))

        val title = if (kind == "timer") "Timer finished" else if (label.isNotBlank()) label else "Alarm"
        val t = UI.label(this, title, 28f, UI.ACCENT, true)
        t.gravity = Gravity.CENTER

        val clock = TextClock(this)
        val fmt = if (Store.is24h(this)) "HH:mm" else "h:mm a"
        clock.format12Hour = fmt
        clock.format24Hour = fmt
        clock.textSize = 72f
        clock.setTextColor(UI.TEXT)
        clock.gravity = Gravity.CENTER

        root.addView(t, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(this, 16)))
        root.addView(clock, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(this, 48)))

        if (kind == "alarm") {
            root.addView(UI.button(this, "Snooze ${AlarmService.SNOOZE_MIN} min", false) {
                send(AlarmService.ACTION_SNOOZE, kind, id)
            }, UI.lp(UI.MATCH, UI.dp(this, 64), 0f, 0, 0, 0, UI.dp(this, 16)))
        }
        root.addView(UI.button(this, "Dismiss", true) {
            send(AlarmService.ACTION_STOP, kind, id)
        }, UI.lp(UI.MATCH, UI.dp(this, 64)))

        setContentView(root)
    }

    private fun send(action: String, kind: String, id: Int) {
        startService(Intent(this, AlarmService::class.java).setAction(action)
            .putExtra("kind", kind).putExtra("id", id))
        finish()
    }
}
