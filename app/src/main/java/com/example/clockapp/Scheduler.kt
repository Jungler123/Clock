package com.example.clockapp

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import java.util.Calendar

object Scheduler {
    const val ACTION_ALARM = "com.example.clockapp.ALARM"
    const val ACTION_SNOOZE = "com.example.clockapp.SNOOZE"
    const val ACTION_TIMER = "com.example.clockapp.TIMER"
    private val FLAGS = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE

    private fun am(c: Context) = c.getSystemService(Context.ALARM_SERVICE) as AlarmManager

    private fun op(c: Context, action: String, id: Int, code: Int): PendingIntent {
        val i = Intent(c, AlarmReceiver::class.java).setAction(action).putExtra("id", id)
        return PendingIntent.getBroadcast(c, code, i, FLAGS)
    }

    private fun showPi(c: Context): PendingIntent =
        PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), FLAGS)

    fun nextTrigger(a: Alarm): Long {
        val now = System.currentTimeMillis()
        for (offset in 0..7) {
            val c = Calendar.getInstance()
            c.add(Calendar.DAY_OF_YEAR, offset)
            c.set(Calendar.HOUR_OF_DAY, a.hour)
            c.set(Calendar.MINUTE, a.minute)
            c.set(Calendar.SECOND, 0)
            c.set(Calendar.MILLISECOND, 0)
            if (c.timeInMillis <= now) continue
            if (a.days == 0) return c.timeInMillis
            val idx = (c.get(Calendar.DAY_OF_WEEK) + 5) % 7 // Mon=0 ... Sun=6
            if ((a.days and (1 shl idx)) != 0) return c.timeInMillis
        }
        return -1L
    }

    fun schedule(c: Context, a: Alarm) {
        val pi = op(c, ACTION_ALARM, a.id, a.id)
        if (!a.enabled) { am(c).cancel(pi); return }
        val t = nextTrigger(a)
        if (t > 0) am(c).setAlarmClock(AlarmManager.AlarmClockInfo(t, showPi(c)), pi)
    }

    fun cancel(c: Context, a: Alarm) {
        am(c).cancel(op(c, ACTION_ALARM, a.id, a.id))
    }

    fun snooze(c: Context, id: Int, minutes: Int) {
        val t = System.currentTimeMillis() + minutes * 60_000L
        am(c).setAlarmClock(AlarmManager.AlarmClockInfo(t, showPi(c)), op(c, ACTION_SNOOZE, id, 200000 + id))
    }

    fun scheduleTimer(c: Context, end: Long) {
        am(c).setAlarmClock(AlarmManager.AlarmClockInfo(end, showPi(c)), op(c, ACTION_TIMER, 0, 100000))
    }

    fun cancelTimer(c: Context) {
        am(c).cancel(op(c, ACTION_TIMER, 0, 100000))
    }

    fun rescheduleAll(c: Context) {
        for (a in Store.loadAlarms(c)) schedule(c, a)
        val end = Store.timerEnd(c)
        if (end > System.currentTimeMillis()) scheduleTimer(c, end) else if (end > 0L) Store.clearTimer(c)
    }
}
