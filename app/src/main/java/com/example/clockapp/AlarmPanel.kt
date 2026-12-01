package com.example.clockapp

import android.app.AlertDialog
import android.content.Context
import android.view.Gravity
import android.view.View
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.NumberPicker
import android.widget.ScrollView
import android.widget.Switch
import android.widget.TextView
import android.widget.Toast
import java.util.Calendar

class AlarmPanel(ctx: Context) : LinearLayout(ctx) {
    private val listBox = LinearLayout(ctx)
    private val nextText: TextView = UI.label(ctx, "", 14f, UI.SUB)
    private val dayNames = arrayOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")

    init {
        orientation = VERTICAL
        setBackgroundColor(UI.BG)
        setPadding(UI.dp(ctx, 20), UI.dp(ctx, 24), UI.dp(ctx, 20), UI.dp(ctx, 8))

        val header = LinearLayout(ctx)
        header.gravity = Gravity.CENTER_VERTICAL
        header.addView(UI.label(ctx, "Alarms", 28f, UI.TEXT, true), UI.lp(0, UI.WRAP, 1f))
        header.addView(UI.button(ctx, "+ New", true) { showEditor(null) })

        listBox.orientation = VERTICAL
        val sv = ScrollView(ctx)
        sv.addView(listBox)

        addView(header, UI.lp(UI.MATCH, UI.WRAP))
        addView(nextText, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, UI.dp(ctx, 4), 0, UI.dp(ctx, 12)))
        addView(sv, UI.lp(UI.MATCH, 0, 1f))
        refresh()
    }

    private fun daysText(d: Int): String = when (d) {
        0 -> "Once"
        127 -> "Every day"
        31 -> "Weekdays"
        96 -> "Weekends"
        else -> (0..6).filter { (d and (1 shl it)) != 0 }.joinToString(", ") { dayNames[it] }
    }

    fun refresh() {
        val ctx = context
        val alarms = Store.loadAlarms(ctx).sortedBy { it.hour * 60 + it.minute }
        val is24 = Store.is24h(ctx)
        listBox.removeAllViews()
        if (alarms.isEmpty()) {
            listBox.addView(UI.label(ctx, "No alarms yet. Tap + New.", 16f, UI.SUB))
        }
        for (a in alarms) {
            listBox.addView(row(a, is24), UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 10)))
        }
        val next = alarms.filter { it.enabled }.map { Scheduler.nextTrigger(it) }.filter { it > 0 }.minOrNull()
        nextText.text = if (next == null) "No upcoming alarms"
        else "Next alarm in " + UI.untilText(next - System.currentTimeMillis())
    }

    private fun row(a: Alarm, is24: Boolean): View {
        val ctx = context
        val row = LinearLayout(ctx)
        row.gravity = Gravity.CENTER_VERTICAL
        row.background = UI.rounded(ctx, UI.CARD)
        row.setPadding(UI.dp(ctx, 16), UI.dp(ctx, 12), UI.dp(ctx, 16), UI.dp(ctx, 12))

        val left = LinearLayout(ctx)
        left.orientation = VERTICAL
        left.addView(UI.label(ctx, UI.fmtTime(a.hour, a.minute, is24), 34f, if (a.enabled) UI.TEXT else UI.SUB))
        val sub = daysText(a.days) + (if (a.label.isNotBlank()) "  •  " + a.label else "")
        left.addView(UI.label(ctx, sub, 14f, UI.SUB))

        val sw = Switch(ctx)
        sw.isChecked = a.enabled
        sw.setOnCheckedChangeListener { _, on ->
            a.enabled = on
            save(a)
            Scheduler.schedule(ctx, a)
            refresh()
        }

        row.addView(left, UI.lp(0, UI.WRAP, 1f))
        row.addView(sw)
        row.setOnClickListener { showEditor(a) }
        row.setOnLongClickListener {
            AlertDialog.Builder(ctx, UI.DIALOG)
                .setMessage("Delete this alarm?")
                .setPositiveButton("Delete") { _, _ -> delete(a) }
                .setNegativeButton("Cancel", null)
                .show()
            true
        }
        return row
    }

    private fun save(a: Alarm) {
        val list = Store.loadAlarms(context)
        val idx = list.indexOfFirst { it.id == a.id }
        if (idx >= 0) list[idx] = a else list.add(a)
        Store.saveAlarms(context, list)
    }

    private fun delete(a: Alarm) {
        Scheduler.cancel(context, a)
        val list = Store.loadAlarms(context)
        list.removeAll { it.id == a.id }
        Store.saveAlarms(context, list)
        refresh()
    }

    private fun picker(ctx: Context, count: Int, value: Int): NumberPicker {
        val p = NumberPicker(ctx)
        p.minValue = 0
        p.maxValue = count - 1
        p.displayedValues = Array(count) { "%02d".format(it) }
        p.value = value
        p.wrapSelectorWheel = true
        return p
    }

    private fun showEditor(existing: Alarm?) {
        val ctx = context
        val now = Calendar.getInstance()
        val h0 = existing?.hour ?: now.get(Calendar.HOUR_OF_DAY)
        val m0 = existing?.minute ?: now.get(Calendar.MINUTE)
        var days = existing?.days ?: 0

        val box = LinearLayout(ctx)
        box.orientation = VERTICAL
        box.setPadding(UI.dp(ctx, 20), UI.dp(ctx, 10), UI.dp(ctx, 20), 0)

        val pickers = LinearLayout(ctx)
        pickers.gravity = Gravity.CENTER
        val hp = picker(ctx, 24, h0)
        val mp = picker(ctx, 60, m0)
        pickers.addView(hp)
        pickers.addView(UI.label(ctx, " : ", 28f))
        pickers.addView(mp)

        val daysRow = LinearLayout(ctx)
        daysRow.gravity = Gravity.CENTER
        val short = arrayOf("M", "T", "W", "T", "F", "S", "S")
        for (i in 0..6) {
            val tv = UI.label(ctx, short[i], 16f)
            tv.gravity = Gravity.CENTER
            fun paint() {
                val on = (days and (1 shl i)) != 0
                tv.background = UI.rounded(ctx, if (on) UI.ACCENT else UI.CARD, 20)
                tv.setTextColor(if (on) android.graphics.Color.BLACK else UI.TEXT)
            }
            paint()
            tv.setOnClickListener { days = days xor (1 shl i); paint() }
            daysRow.addView(tv, UI.lp(UI.dp(ctx, 38), UI.dp(ctx, 38), 0f, UI.dp(ctx, 3), 0, UI.dp(ctx, 3), 0))
        }

        val labelBox = EditText(ctx)
        labelBox.hint = "Label (optional)"
        labelBox.setSingleLine()
        labelBox.setText(existing?.label ?: "")

        box.addView(pickers, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 16)))
        box.addView(UI.label(ctx, "Repeat (none selected = once)", 12f, UI.SUB))
        box.addView(daysRow, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, UI.dp(ctx, 6), 0, UI.dp(ctx, 8)))
        box.addView(labelBox, UI.lp(UI.MATCH, UI.WRAP))

        val builder = AlertDialog.Builder(ctx, UI.DIALOG)
            .setTitle(if (existing == null) "New alarm" else "Edit alarm")
            .setView(ScrollView(ctx).apply { addView(box) })
            .setPositiveButton("Save") { _, _ ->
                val a = existing ?: Alarm(Store.nextAlarmId(ctx), 0, 0, 0, true, "")
                a.hour = hp.value
                a.minute = mp.value
                a.days = days
                a.label = labelBox.text.toString().trim()
                a.enabled = true
                save(a)
                Scheduler.schedule(ctx, a)
                val t = Scheduler.nextTrigger(a)
                if (t > 0) Toast.makeText(ctx, "Alarm in " + UI.untilText(t - System.currentTimeMillis()), Toast.LENGTH_SHORT).show()
                refresh()
            }
            .setNegativeButton("Cancel", null)
        if (existing != null) builder.setNeutralButton("Delete") { _, _ -> delete(existing) }
        builder.show()
    }
}
