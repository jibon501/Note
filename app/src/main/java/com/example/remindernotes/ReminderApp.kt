package com.example.remindernotes

import android.app.Application
import com.example.remindernotes.alarm.AlarmNotifier

class ReminderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AlarmNotifier.createChannel(this)
    }
}
