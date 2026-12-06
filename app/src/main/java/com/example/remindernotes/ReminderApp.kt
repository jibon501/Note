package com.example.remindernotes

import android.app.Application
import com.example.remindernotes.alarm.AlarmNotifier
import com.example.remindernotes.data.AppDatabase

class ReminderApp : Application() {
    override fun onCreate() {
        super.onCreate()
        AppDatabase.init(this)   // Service/Receiver চালুর আগেই ডেটাবেস তৈরি
        AlarmNotifier.createChannel(this)
    }
}
