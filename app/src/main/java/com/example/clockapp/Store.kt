package com.example.clockapp

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

// days: bitmask, bit0 = Monday ... bit6 = Sunday. 0 = one-time alarm.
data class Alarm(val id: Int, var hour: Int, var minute: Int, var days: Int, var enabled: Boolean, var label: String)

object Store {
    private fun p(c: Context) = c.getSharedPreferences("clockapp", Context.MODE_PRIVATE)

    fun loadAlarms(c: Context): MutableList<Alarm> {
        val arr = JSONArray(p(c).getString("alarms", "[]") ?: "[]")
        val out = mutableListOf<Alarm>()
        for (i in 0 until arr.length()) {
            val o = arr.getJSONObject(i)
            out.add(Alarm(o.getInt("id"), o.getInt("h"), o.getInt("m"), o.getInt("d"), o.getBoolean("e"), o.optString("l", "")))
        }
        return out
    }

    fun saveAlarms(c: Context, list: List<Alarm>) {
        val arr = JSONArray()
        for (a in list) {
            val o = JSONObject()
            o.put("id", a.id); o.put("h", a.hour); o.put("m", a.minute)
            o.put("d", a.days); o.put("e", a.enabled); o.put("l", a.label)
            arr.put(o)
        }
        p(c).edit().putString("alarms", arr.toString()).apply()
    }

    fun nextAlarmId(c: Context): Int {
        val n = p(c).getInt("nextId", 1)
        p(c).edit().putInt("nextId", n + 1).apply()
        return n
    }

    fun is24h(c: Context): Boolean = p(c).getBoolean("is24h", false)
    fun set24h(c: Context, v: Boolean) { p(c).edit().putBoolean("is24h", v).apply() }

    fun zones(c: Context): MutableList<String> {
        val s = p(c).getString("zones", "") ?: ""
        return if (s.isEmpty()) mutableListOf() else s.split(",").toMutableList()
    }
    fun saveZones(c: Context, l: List<String>) { p(c).edit().putString("zones", l.joinToString(",")).apply() }

    // Timer state: end = wall-clock end time (0 = not running), total = chosen duration, paused = remaining ms while paused
    fun timerEnd(c: Context): Long = p(c).getLong("tEnd", 0L)
    fun timerTotal(c: Context): Long = p(c).getLong("tTotal", 0L)
    fun timerPaused(c: Context): Long = p(c).getLong("tPaused", 0L)
    fun setTimer(c: Context, end: Long, total: Long, paused: Long) {
        p(c).edit().putLong("tEnd", end).putLong("tTotal", total).putLong("tPaused", paused).apply()
    }
    fun clearTimer(c: Context) { setTimer(c, 0L, 0L, 0L) }
}
