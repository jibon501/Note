package com.example.remindernotes.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    /** যেকোনো পরিবর্তনে নিজে নতুন তালিকা emit করে (live update) */
    @Query("SELECT * FROM reminders ORDER BY triggerAt ASC")
    fun observeAll(): Flow<List<Reminder>>

    @Query("SELECT * FROM reminders WHERE completed = 0")
    suspend fun pending(): List<Reminder>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(r: Reminder)

    // সময় ভবিষ্যতে হলে আবার "অসম্পন্ন" হয়ে যায়
    @Query(
        "UPDATE reminders SET title = :title, description = :descr, triggerAt = :at, " +
            "completed = CASE WHEN :at > :now THEN 0 ELSE completed END WHERE id = :id"
    )
    suspend fun update(id: String, title: String, descr: String, at: Long, now: Long)

    @Query("UPDATE reminders SET completed = :done WHERE id = :id")
    suspend fun setCompleted(id: String, done: Boolean)

    @Query("UPDATE reminders SET triggerAt = :at, completed = 0 WHERE id = :id")
    suspend fun snooze(id: String, at: Long)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun delete(id: String)
}
