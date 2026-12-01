package com.example.clockapp

import android.Manifest
import android.app.Activity
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.View
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var content: FrameLayout
    private lateinit var tabs: List<TextView>
    private lateinit var panels: List<View>
    private lateinit var alarmPanel: AlarmPanel
    private var current = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = UI.BG
        window.navigationBarColor = UI.CARD

        val root = LinearLayout(this)
        root.orientation = LinearLayout.VERTICAL
        root.setBackgroundColor(UI.BG)

        content = FrameLayout(this)
        alarmPanel = AlarmPanel(this)
        panels = listOf(ClockPanel(this), alarmPanel, TimerPanel(this), StopwatchPanel(this))

        val bar = LinearLayout(this)
        bar.setBackgroundColor(UI.CARD)
        val names = listOf("🕒\nClock", "⏰\nAlarm", "⏳\nTimer", "⏱\nStopwatch")
        val list = mutableListOf<TextView>()
        for (i in names.indices) {
            val tv = UI.label(this, names[i], 12f, UI.SUB)
            tv.gravity = Gravity.CENTER
            tv.setPadding(0, UI.dp(this, 8), 0, UI.dp(this, 8))
            tv.setOnClickListener { select(i) }
            bar.addView(tv, UI.lp(0, UI.WRAP, 1f))
            list.add(tv)
        }
        tabs = list

        root.addView(content, UI.lp(UI.MATCH, 0, 1f))
        root.addView(bar, UI.lp(UI.MATCH, UI.WRAP))
        setContentView(root)
        select(0)

        if (Build.VERSION.SDK_INT >= 33 &&
            checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1)
        }
    }

    private fun select(i: Int) {
        current = i
        content.removeAllViews()
        content.addView(panels[i], FrameLayout.LayoutParams(UI.MATCH, UI.MATCH))
        for (k in tabs.indices) tabs[k].setTextColor(if (k == i) UI.ACCENT else UI.SUB)
        if (i == 1) alarmPanel.refresh()
    }

    override fun onResume() {
        super.onResume()
        alarmPanel.refresh()
    }
}
