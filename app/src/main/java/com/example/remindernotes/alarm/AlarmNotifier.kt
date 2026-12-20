package com.example.remindernotes.alarm

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.RingtoneManager
import android.widget.RemoteViews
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

    /** নোটিফিকেশনে:  −  [N মিনিট স্নুজ]  +   এবং বন্ধ করার বাটন */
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
        fun svc(action: String, offset: Int) = PendingIntent.getService(
            ctx, id.hashCode() + offset, serviceIntent(ctx, action, id, title, desc), flags
        )
        val snooze = svc(AlarmService.ACTION_SNOOZE, 1)
        val dismiss = svc(AlarmService.ACTION_DISMISS, 2)
        val minus = svc(AlarmService.ACTION_MINUS, 3)
        val plus = svc(AlarmService.ACTION_PLUS, 4)

        val text = desc.ifBlank { ctx.getString(R.string.alarm_ringing) }
        val label = ctx.getString(R.string.snooze_btn, SnoozePrefs.get(ctx))

        fun bind(layout: Int): RemoteViews = RemoteViews(ctx.packageName, layout).apply {
            setTextViewText(R.id.title, title)
            setTextViewText(R.id.snooze, label)
            setOnClickPendingIntent(R.id.snooze, snooze)
            setOnClickPendingIntent(R.id.minus, minus)
            setOnClickPendingIntent(R.id.plus, plus)
            setOnClickPendingIntent(R.id.dismiss, dismiss)
        }
        val small = bind(R.layout.notification_alarm_small)
        val big = bind(R.layout.notification_alarm_big).apply {
            setTextViewText(R.id.text, text)
            setTextViewText(R.id.dismiss, ctx.getString(R.string.dismiss))
        }

        return NotificationCompat.Builder(ctx, channel)
            .setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
            .setContentTitle(title)
            .setContentText(text)
            .setStyle(NotificationCompat.DecoratedCustomViewStyle())
            .setCustomContentView(small)
            .setCustomHeadsUpContentView(small)
            .setCustomBigContentView(big)
            .setCategory(NotificationCompat.CATEGORY_ALARM)
            .setPriority(NotificationCompat.PRIORITY_MAX)
            .setVisibility(NotificationCompat.VISIBILITY_PUBLIC)
            .setOngoing(true)
            .setAutoCancel(false)
            .setOnlyAlertOnce(true)
            .setFullScreenIntent(open, true)
            .setContentIntent(open)
            .build()
    }

    fun postFallback(ctx: Context, id: String, title: String, desc: String) {
        ctx.getSystemService(NotificationManager::class.java)
            .notify(id.hashCode(), build(ctx, id, title, desc, FALLBACK_CHANNEL_ID))
    }
}
