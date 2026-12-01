package com.example.clockapp

import android.app.AlertDialog
import android.content.Context
import android.text.Editable
import android.text.TextWatcher
import android.view.Gravity
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.LinearLayout
import android.widget.ListView
import android.widget.ScrollView
import android.widget.TextClock
import android.widget.Toast
import java.util.TimeZone
import kotlin.math.abs

class ClockPanel(ctx: Context) : ScrollView(ctx) {
    private val zonesBox = LinearLayout(ctx)
    private val timeClock = TextClock(ctx)
    private val dateClock = TextClock(ctx)
    private val toggle: Button
    private var is24 = Store.is24h(ctx)

    init {
        setBackgroundColor(UI.BG)
        val root = LinearLayout(ctx)
        root.orientation = LinearLayout.VERTICAL
        root.setPadding(UI.dp(ctx, 20), UI.dp(ctx, 40), UI.dp(ctx, 20), UI.dp(ctx, 20))

        timeClock.textSize = 56f
        timeClock.setTextColor(UI.TEXT)
        timeClock.gravity = Gravity.CENTER
        timeClock.fontFeatureSettings = "tnum"

        dateClock.textSize = 18f
        dateClock.setTextColor(UI.ACCENT)
        dateClock.gravity = Gravity.CENTER
        dateClock.format12Hour = "EEEE, MMMM d, yyyy"
        dateClock.format24Hour = "EEEE, MMMM d, yyyy"

        val tzLabel = UI.label(ctx, TimeZone.getDefault().id.replace('_', ' '), 14f, UI.SUB)
        tzLabel.gravity = Gravity.CENTER

        toggle = UI.button(ctx, "", false) {
            is24 = !is24
            Store.set24h(ctx, is24)
            applyFormat()
        }

        val header = LinearLayout(ctx)
        header.gravity = Gravity.CENTER_VERTICAL
        header.addView(UI.label(ctx, "World clocks", 20f, UI.TEXT, true), UI.lp(0, UI.WRAP, 1f))
        header.addView(UI.button(ctx, "+ Add", true) { showAddDialog() })

        zonesBox.orientation = LinearLayout.VERTICAL

        root.addView(timeClock, UI.lp(UI.MATCH, UI.WRAP))
        root.addView(dateClock, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, UI.dp(ctx, 4), 0, 0))
        root.addView(tzLabel, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, UI.dp(ctx, 2), 0, UI.dp(ctx, 12)))
        root.addView(toggle, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 24)))
        root.addView(header, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 8)))
        root.addView(zonesBox, UI.lp(UI.MATCH, UI.WRAP))
        root.addView(UI.label(ctx, "Long-press a city to remove it.", 12f, UI.SUB),
            UI.lp(UI.MATCH, UI.WRAP, 0f, 0, UI.dp(ctx, 8), 0, 0))
        addView(root)
        applyFormat()
    }

    private fun pretty(id: String) = id.substringAfterLast('/').replace('_', ' ')

    private fun offsetText(id: String): String {
        val tz = TimeZone.getTimeZone(id)
        val mins = tz.getOffset(System.currentTimeMillis()) / 60000
        val sign = if (mins < 0) "-" else "+"
        return "UTC%s%d:%02d  •  %s".format(sign, abs(mins) / 60, abs(mins) % 60, id.substringBefore('/'))
    }

    private fun applyFormat() {
        val f = if (is24) "HH:mm:ss" else "h:mm:ss a"
        timeClock.format12Hour = f
        timeClock.format24Hour = f
        toggle.text = if (is24) "Switch to 12-hour format" else "Switch to 24-hour format"
        renderZones()
    }

    private fun renderZones() {
        val ctx = context
        zonesBox.removeAllViews()
        val f = if (is24) "HH:mm" else "h:mm a"
        val zones = Store.zones(ctx)
        if (zones.isEmpty()) {
            zonesBox.addView(UI.label(ctx, "No world clocks yet. Tap + Add.", 15f, UI.SUB))
            return
        }
        for (id in zones) {
            val row = LinearLayout(ctx)
            row.gravity = Gravity.CENTER_VERTICAL
            row.background = UI.rounded(ctx, UI.CARD)
            row.setPadding(UI.dp(ctx, 16), UI.dp(ctx, 14), UI.dp(ctx, 16), UI.dp(ctx, 14))

            val left = LinearLayout(ctx)
            left.orientation = LinearLayout.VERTICAL
            left.addView(UI.label(ctx, pretty(id), 18f))
            left.addView(UI.label(ctx, offsetText(id), 12f, UI.SUB))

            val clk = TextClock(ctx)
            clk.timeZone = id
            clk.format12Hour = f
            clk.format24Hour = f
            clk.textSize = 26f
            clk.setTextColor(UI.ACCENT)
            clk.fontFeatureSettings = "tnum"

            row.addView(left, UI.lp(0, UI.WRAP, 1f))
            row.addView(clk)
            row.setOnLongClickListener {
                AlertDialog.Builder(ctx, UI.DIALOG)
                    .setMessage("Remove ${pretty(id)}?")
                    .setPositiveButton("Remove") { _, _ ->
                        val l = Store.zones(ctx)
                        l.remove(id)
                        Store.saveZones(ctx, l)
                        renderZones()
                    }
                    .setNegativeButton("Cancel", null)
                    .show()
                true
            }
            zonesBox.addView(row, UI.lp(UI.MATCH, UI.WRAP, 0f, 0, 0, 0, UI.dp(ctx, 10)))
        }
    }

    private fun showAddDialog() {
        val ctx = context
        val ids = TimeZone.getAvailableIDs()
            .filter { it.contains("/") && !it.startsWith("Etc/") && !it.startsWith("SystemV/") }
            .sorted()
        var current: List<String> = ids

        val box = LinearLayout(ctx)
        box.orientation = LinearLayout.VERTICAL
        box.setPadding(UI.dp(ctx, 16), UI.dp(ctx, 8), UI.dp(ctx, 16), 0)

        val search = EditText(ctx)
        search.hint = "Search city or region"
        search.setSingleLine()

        val lv = ListView(ctx)
        val adapter = ArrayAdapter<String>(ctx, android.R.layout.simple_list_item_1, ArrayList(ids))
        lv.adapter = adapter

        fun refilter(q: String) {
            val key = q.trim().replace(' ', '_')
            current = ids.filter { it.contains(key, ignoreCase = true) }
            adapter.clear()
            adapter.addAll(current)
            adapter.notifyDataSetChanged()
        }

        search.addTextChangedListener(object : TextWatcher {
            override fun afterTextChanged(s: Editable?) { refilter(s?.toString() ?: "") }
            override fun beforeTextChanged(s: CharSequence?, st: Int, c: Int, a: Int) {}
            override fun onTextChanged(s: CharSequence?, st: Int, b: Int, c: Int) {}
        })

        box.addView(search, UI.lp(UI.MATCH, UI.WRAP))
        box.addView(lv, UI.lp(UI.MATCH, UI.dp(ctx, 360)))

        val dlg = AlertDialog.Builder(ctx, UI.DIALOG)
            .setTitle("Add world clock")
            .setView(box)
            .setNegativeButton("Cancel", null)
            .create()

        lv.setOnItemClickListener { _, _, pos, _ ->
            val id = current[pos]
            val l = Store.zones(ctx)
            if (l.contains(id)) {
                Toast.makeText(ctx, "Already added", Toast.LENGTH_SHORT).show()
            } else {
                l.add(id)
                Store.saveZones(ctx, l)
                renderZones()
            }
            dlg.dismiss()
        }
        dlg.show()
    }
}
