package com.example.clockapp

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(c: Context, i: Intent) {
        val action = i.action
        if (action == Intent.ACTION_BOOT_COMPLETED || action == Intent.ACTION_MY_PACKAGE_REPLACED) {
            Scheduler.rescheduleAll(c)
            return
        }
        val id = i.getIntExtra("id", 0)
        var kind = "alarm"
        when (action) {
            Scheduler.ACTION_ALARM -> {
                val list = Store.loadAlarms(c)
                val a = list.find { it.id == id }
                if (a != null) {
                    if (a.days == 0) { a.enabled = false; Store.saveAlarms(c, list) } else Scheduler.schedule(c, a)
                }
            }
            Scheduler.ACTION_SNOOZE -> { /* just ring again */ }
            Scheduler.ACTION_TIMER -> { kind = "timer"; Store.clearTimer(c) }
            else -> return
        }
        val svc = Intent(c, AlarmService::class.java)
            .setAction(AlarmService.ACTION_START)
            .putExtra("kind", kind)
            .putExtra("id", id)
        c.startForegroundService(svc)
    }
}
