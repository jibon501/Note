package com.example.remindernotes.alarm

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import androidx.core.content.ContextCompat

class AlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val svc = Intent(context, AlarmService::class.java).apply {
            action = AlarmService.ACTION_START
            putExtras(intent)
        }
        try {
            ContextCompat.startForegroundService(context, svc)
        } catch (e: Exception) {
            // Service চালু করা না গেলে অন্তত সাউন্ডসহ full-screen notification
            AlarmNotifier.postFallback(
                context,
                intent.getStringExtra(AlarmKeys.ID).orEmpty(),
                intent.getStringExtra(AlarmKeys.TITLE).orEmpty(),
                intent.getStringExtra(AlarmKeys.DESC).orEmpty()
            )
        }
    }
}
