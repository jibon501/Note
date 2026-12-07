package com.example.remindernotes.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import androidx.core.app.NotificationCompat
import com.example.remindernotes.R

object AlarmNotifier {
    const val CHANNEL_ID = "alarm_channel"            // সাউন্ড বাজায় AlarmService
    const val FALLBACK_CHANNEL_ID = "alarm_fallback"  // Service চালু না হলে নিজের সাউন্ড

    fun createChannel(ctx: Context) {
        val nm = ctx.getSystemService(NotificationManager::class.java)
        val main = NotificationChannel(
            CHANNEL_ID, ctx.getString(R.string.alarm_channel), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = ctx.getString(R.string.alarm_channel_desc)
            setSound(null, null)
            enableVibration(false)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        val fallback = NotificationChannel(
            FALLBACK_CHANNEL_ID, ctx.getString(R.string.alarm_channel), NotificationManager.IMPORTANCE_HIGH
        ).apply {
            description = ctx.getString(R.string.alarm_channel_desc)
            setSound(
                RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM),
                AudioAttributes.Builder().setUsage(AudioAttributes.USAGE_ALARM).build()
            )
            enableVibration(true)
            lockscreenVisibility = Notification.VISIBILITY_PUBLIC
        }
        nm.createNotificationChannels(listOf(main, fallback))
    }

    private fun serviceIntent(ctx: Context, action: String, id: String, title: String, desc: String) =
        Intent(ctx, AlarmService::class.java).setAction(action)
            .putExtra(AlarmKeys.ID, id).putExtra(AlarmKeys.TITLE, title).putExtra(AlarmKeys.DESC, desc)

    fun build(
        ctx: Context, id: String, title: String, desc: String, channel: String = CHANNEL_ID
    ): Notification {
        val flags = PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        val open = PendingIntent.getActivity(
            ctx, id.hashCode(),
            Intent(ctx, AlarmActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                .putExtra(AlarmKeys.ID, id).putExtra(AlarmKeys.TITLE, title).putExtra(AlarmKeys.DESC, desc),
            flags
        )
        val snooze = PendingIntent.getService(
            ctx, id.hashCode() + 1, serviceIntent(ctx, AlarmService.ACTION_SNOOZE, id, title, desc), flags
        )
        val dismiss = PendingIntent.getService(
            ctx, id.hashCode() + 2, serviceIntent(ctx, AlarmService.ACTION_DISMISS, id, title, desc), flags
        )
        return NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(desc.ifBlank { ctx.getString(R.string.alarm_ringing) })
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setFullScreenIntent(open, true)
            .setContentIntent(open)
            .addAction(0, ctx.getString(R.string.snooze_btn), snooze)
            .addAction(0, ctx.getString(R.string.dismiss), dismiss)
            .build()
    }

    fun postFallback(ctx: Context, id: String, title: String, desc: String) {
        ctx.getSystemService(NotificationManager::class.java)
            .notify(id.hashCode(), build(ctx, id, title, desc, FALLBACK_CHANNEL_ID))
    }
}
