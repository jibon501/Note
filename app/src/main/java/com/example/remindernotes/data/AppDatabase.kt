package com.example.remindernotes.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(entities = [Reminder::class], version = 2, exportSchema = false)
abstract class AppDatabase : RoomDatabase() {

    abstract fun reminderDao(): ReminderDao

    companion object {
        lateinit var instance: AppDatabase
            private set

        /** ভয়েস নোটের জন্য নতুন কলাম; আগের নোট অক্ষত থাকে */
        private val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE reminders ADD COLUMN audioPath TEXT")
            }
        }

        fun init(ctx: Context) {
            if (!::instance.isInitialized) {
                instance = Room.databaseBuilder(ctx.applicationContext, AppDatabase::class.java, "reminders.db")
                    .addMigrations(MIGRATION_1_2)
                    .build()
            }
        }
    }
}
