package com.example.remindernotes

import android.app.Application
import androidx.glance.appwidget.updateAll
import com.example.remindernotes.alarm.AlarmNotifier
import com.example.remindernotes.data.AppDatabase
import com.example.remindernotes.widget.ReminderWidget
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

class ReminderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppDatabase.init(this)   // Service/Receiver চালুর আগেই ডেটাবেস তৈরি
        AlarmNotifier.createChannel(this)

        // ডেটাবেস বদলালেই হোম স্ক্রিন উইজেট নিজে আপডেট হবে
        CoroutineScope(SupervisorJob() + Dispatchers.Default).launch {
            AppDatabase.instance.reminderDao().observeAll().collectLatest {
                runCatching { ReminderWidget().updateAll(this@ReminderApp) }
            }
        }
    }
}
