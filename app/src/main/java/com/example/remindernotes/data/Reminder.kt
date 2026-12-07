package com.example.remindernotes.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/** লোকাল টেবিল: reminders (UUID id, তাই পরে PC সিঙ্কে সহজে মেলানো যাবে) */
@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val triggerAt: Long = 0L,      // epoch millis (অ্যালার্মের সময়)
    val completed: Boolean = false,
    val createdAt: Long = 0L
)
