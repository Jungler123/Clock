package com.example.clockapp

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.drawable.Icon
import android.media.AudioAttributes
import android.media.Ringtone
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import java.util.Calendar

class AlarmService : Service() {
    companion object {
        const val ACTION_START = "com.example.clockapp.START"
        const val ACTION_STOP = "com.example.clockapp.STOP"
        const val ACTION_SNOOZE = "com.example.clockapp.SNOOZE_NOW"
        const val CHANNEL = "alarm_channel"
        const val NOTIF_ID = 42
        const val SNOOZE_MIN = 10
    }

    private var ringtone: Ringtone? = null
    private var vibrator: Vibrator? = null
    private val handler = Handler(Looper.getMainLooper())
    private var kind = "alarm"
    private var alarmId = 0

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val k = intent?.getStringExtra("kind") ?: kind
        val id = intent?.getIntExtra("id", alarmId) ?: alarmId
        when (intent?.action) {
            ACTION_STOP -> { shutdown(); return START_NOT_STICKY }
            ACTION_SNOOZE -> {
                if (k == "alarm") Scheduler.snooze(this, id, SNOOZE_MIN)
                shutdown()
                return START_NOT_STICKY
            }
        }
        kind = k
        alarmId = id
        showNotification()
        startSound()
        handler.removeCallbacksAndMessages(null)
        handler.postDelayed({ shutdown() }, 5 * 60 * 1000L)   // auto-stop after 5 minutes
        return START_NOT_STICKY
    }

    private fun showNotification() {
        val nm = getSystemService(NotificationManager::class.java)
        val ch = NotificationChannel(CHANNEL, "Alarms & timers", NotificationManager.IMPORTANCE_HIGH)
        ch.setSound(null, null)
        ch.enableVibration(false)
        nm.createNotificationChannel(ch)

        val flags = PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        val ring = Intent(this, RingActivity::class.java)
            .putExtra("kind", kind).putExtra("id", alarmId)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        val fullScreen = PendingIntent.getActivity(this, 1, ring, flags)

        val stop = PendingIntent.getService(this, 2,
            Intent(this, AlarmService::class.java).setAction(ACTION_STOP)
                .putExtra("kind", kind).putExtra("id", alarmId), flags)
        val snooze = PendingIntent.getService(this, 3,
            Intent(this, AlarmService::class.java).setAction(ACTION_SNOOZE)
                .putExtra("kind", kind).putExtra("id", alarmId), flags)

        val label = Store.loadAlarms(this).find { it.id == alarmId }?.label ?: ""
        val title = if (kind == "timer") "Timer finished" else if (label.isNotBlank()) label else "Alarm"
        val text = if (kind == "timer") "Time's up!" else {
            val c = Calendar.getInstance()
            UI.fmtTime(c.get(Calendar.HOUR_OF_DAY), c.get(Calendar.MINUTE), Store.is24h(this))
        }

        val b = Notification.Builder(this, CHANNEL)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setCategory(Notification.CATEGORY_ALARM)
            .setContentIntent(fullScreen)
            .setFullScreenIntent(fullScreen, true)
            .setOngoing(true)
            .addAction(Notification.Action.Builder(
                Icon.createWithResource(this, android.R.drawable.ic_menu_close_clear_cancel), "Dismiss", stop).build())
        if (kind == "alarm") {
            b.addAction(Notification.Action.Builder(
                Icon.createWithResource(this, android.R.drawable.ic_popup_sync), "Snooze $SNOOZE_MIN min", snooze).build())
        }
        startForeground(NOTIF_ID, b.build(), ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK)
    }

    private fun startSound() {
        stopSound()
        val uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_RINGTONE)
        val r = RingtoneManager.getRingtone(this, uri)
        if (r != null) {
            r.audioAttributes = AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_ALARM)
                .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                .build()
            r.isLooping = true
            r.play()
            ringtone = r
        }
        val v: Vibrator? = if (Build.VERSION.SDK_INT >= 31)
            getSystemService(VibratorManager::class.java)?.defaultVibrator
        else
            @Suppress("DEPRECATION") (getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator)
        v?.vibrate(VibrationEffect.createWaveform(longArrayOf(0, 600, 600), 0))
        vibrator = v
    }

    private fun stopSound() {
        ringtone?.stop()
        ringtone = null
        vibrator?.cancel()
        vibrator = null
    }

    private fun shutdown() {
        stopSound()
        handler.removeCallbacksAndMessages(null)
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        stopSound()
        handler.removeCallbacksAndMessages(null)
        super.onDestroy()
    }
}
