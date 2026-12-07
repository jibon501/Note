package com.example.remindernotes.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(entities = [Reminder::class], version = 1, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun reminderDao(): ReminderDao

    companion object {
        lateinit var instance: AppDatabase
            private set

        fun init(ctx: Context) {
            if (!::instance.isInitialized) {
                instance = Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "reminders.db")
                    .build()
            }
        }
    }
}
