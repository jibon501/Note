package com.example.remindernotes.data

/** Firestore document: users/{uid}/reminders/{id} */
data class Reminder(
    val id: String = "",
    val title: String = "",
    val description: String = "",
    val triggerAt: Long = 0L,      // epoch millis (alarm time)
    val completed: Boolean = false,
    val createdAt: Long = 0L
)
