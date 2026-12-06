package com.example.remindernotes.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.util.Log
import com.example.remindernotes.data.ReminderRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

/** রিবুট / সময় বদল / অ্যাপ আপডেটের পর অ্যালার্ম আবার সেট করে */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val app = context.applicationContext
        val result = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val now = System.currentTimeMillis()
                ReminderRepository().pendingFromCache()
                    .filter { it.triggerAt > now }
                    .forEach { AlarmScheduler.schedule(app, it) }
            } catch (e: Exception) {
                Log.e("BootReceiver", "reschedule failed", e)
            } finally {
                result.finish()
            }
        }
    }
}
