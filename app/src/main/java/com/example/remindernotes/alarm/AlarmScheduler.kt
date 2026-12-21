package com.example.remindernotes.alarm

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import com.example.remindernotes.MainActivity
import com.example.remindernotes.data.Reminder
import com.example.remindernotes.data.alarmBody
import com.example.remindernotes.data.shortLabel

object AlarmKeys {
    const val ID = "id"
    const val TITLE = "title"
    const val DESC = "desc"
}

object AlarmScheduler {

    fun canScheduleExact(ctx: Context): Boolean =
        Build.VERSION.SDK_INT < Build.VERSION_CODES.S ||
            ctx.getSystemService(AlarmManager::class.java).canScheduleExactAlarms()

    private fun pending(ctx: Context, r: Reminder): PendingIntent {
        val i = Intent(ctx, AlarmReceiver::class.java)
            .putExtra(AlarmKeys.ID, r.id)
            .putExtra(AlarmKeys.TITLE, r.shortLabel())   // নোটের প্রথম লাইন
            .putExtra(AlarmKeys.DESC, r.alarmBody())     // বাকি অংশ
        return PendingIntent.getBroadcast(
            ctx, r.id.hashCode(), i,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    /** একই id-তে আবার কল করলে আগের অ্যালার্ম replace হয় (idempotent) */
    fun schedule(ctx: Context, r: Reminder) {
        val am = ctx.getSystemService(AlarmManager::class.java)
        val pi = pending(ctx, r)
        if (canScheduleExact(ctx)) {
            // setAlarmClock = Doze-এও ঠিক সময়ে বাজে
            val show = PendingIntent.getActivity(
                ctx, 0, Intent(ctx, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
            )
            am.setAlarmClock(AlarmManager.AlarmClockInfo(r.triggerAt, show), pi)
        } else {
            am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, r.triggerAt, pi)
        }
    }

    fun cancel(ctx: Context, id: String) {
        ctx.getSystemService(AlarmManager::class.java).cancel(pending(ctx, Reminder(id = id)))
    }
}
