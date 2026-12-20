package com.example.remindernotes.alarm

import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.RingtoneManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.PowerManager
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.core.app.ServiceCompat
import com.example.remindernotes.data.Reminder
import com.example.remindernotes.data.ReminderRepository

/** অ্যালার্ম সাউন্ড + ভাইব্রেশন চালায়; Snooze / Dismiss / (−, +) হ্যান্ডেল করে */
class AlarmService : Service() {

    private var player: MediaPlayer? = null
    private var wakeLock: PowerManager.WakeLock? = null
    private val handler = Handler(Looper.getMainLooper())

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val id = intent?.getStringExtra(AlarmKeys.ID).orEmpty()
        val title = intent?.getStringExtra(AlarmKeys.TITLE).orEmpty()
        val desc = intent?.getStringExtra(AlarmKeys.DESC).orEmpty()
        when (intent?.action) {
            ACTION_SNOOZE -> { snooze(id, title, desc); stopAlarm(id) }
            ACTION_DISMISS -> stopAlarm(id)
            ACTION_MINUS, ACTION_PLUS -> {
                val step = SnoozePrefs.STEP
                SnoozePrefs.change(this, if (intent?.action == ACTION_PLUS) step else -step)
                getSystemService(NotificationManager::class.java)
                    .notify(id.hashCode(), AlarmNotifier.build(this, id, title, desc))
                if (player == null) stopSelf()
            }
            else -> startAlarm(id, title, desc)
        }
        return START_NOT_STICKY
    }

    private fun startAlarm(id: String, title: String, desc: String) {
        stopPlayback()
        ServiceCompat.startForeground(
            this, id.hashCode(), AlarmNotifier.build(this, id, title, desc),
            if (Build.VERSION.SDK_INT >= 29) ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK else 0
        )
        wakeLock = getSystemService(PowerManager::class.java)
            .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "remindernotes:alarm")
            .apply { acquire(TIMEOUT_MS + 5_000) }
        startSound()
        startVibration()
        handler.postDelayed({ stopAlarm(id) }, TIMEOUT_MS) // ২ মিনিট পর অটো-বন্ধ
    }

    private fun startSound() {
        runCatching {
            player = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_ALARM)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                        .build()
                )
                setDataSource(
                    this@AlarmService, RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                )
                isLooping = true
                prepare()
                start()
            }
        }
    }

    @Suppress("DEPRECATION")
    private fun vibrator(): Vibrator =
        if (Build.VERSION.SDK_INT >= 31) getSystemService(VibratorManager::class.java).defaultVibrator
        else getSystemService(VIBRATOR_SERVICE) as Vibrator

    @Suppress("DEPRECATION")
    private fun startVibration() {
        vibrator().vibrate(
            VibrationEffect.createWaveform(longArrayOf(0, 700, 500), 0),
            AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
        )
    }

    private fun snooze(id: String, title: String, desc: String) {
        if (id.isEmpty()) return
        val at = System.currentTimeMillis() + SnoozePrefs.get(this) * 60_000L
        AlarmScheduler.schedule(this, Reminder(id = id, title = title, description = desc, triggerAt = at))
        ReminderRepository().snooze(id, at)
    }

    private fun stopPlayback() {
        handler.removeCallbacksAndMessages(null)
        runCatching { player?.stop() }
        player?.release()
        player = null
        vibrator().cancel()
        wakeLock?.takeIf { it.isHeld }?.release()
        wakeLock = null
    }

    private fun stopAlarm(id: String) {
        stopPlayback()
        sendBroadcast(Intent(ACTION_STOPPED).setPackage(packageName)) // AlarmActivity বন্ধ করতে
        stopForeground(STOP_FOREGROUND_REMOVE)
        getSystemService(NotificationManager::class.java).cancel(id.hashCode())
        stopSelf()
    }

    override fun onDestroy() {
        stopPlayback()
        super.onDestroy()
    }

    companion object {
        const val ACTION_START = "com.example.remindernotes.START"
        const val ACTION_SNOOZE = "com.example.remindernotes.SNOOZE"
        const val ACTION_DISMISS = "com.example.remindernotes.DISMISS"
        const val ACTION_MINUS = "com.example.remindernotes.MINUS"
        const val ACTION_PLUS = "com.example.remindernotes.PLUS"
        const val ACTION_STOPPED = "com.example.remindernotes.STOPPED"
        private const val TIMEOUT_MS = 120_000L
    }
}
