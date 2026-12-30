package com.example.remindernotes.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import java.util.UUID

/**
 * লোকাল টেবিল: reminders (UUID id, তাই পরে PC সিঙ্কে সহজে মেলানো যাবে)
 * নতুন নোটে title খালি থাকে, পুরো লেখা description-এ থাকে।
 * ভয়েস নোটে audioPath-এ রেকর্ড করা ফাইলের পাথ থাকে।
 */
@Entity(tableName = "reminders")
data class Reminder(
    @PrimaryKey val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val description: String = "",
    val triggerAt: Long = 0L,      // epoch millis (অ্যালার্মের সময়); 0 = অ্যালার্ম নেই
    val completed: Boolean = false,
    val createdAt: Long = 0L,
    val audioPath: String? = null
)

/** কার্ডে যা মূল লেখা হিসেবে দেখাবে (পুরনো নোটে title, নতুন নোটে পুরো লেখা) */
fun Reminder.mainText(): String = title.ifBlank { description }

/** মূল লেখার নিচের অতিরিক্ত অংশ (শুধু পুরনো title-ওয়ালা নোটে) */
fun Reminder.subText(): String = if (title.isBlank()) "" else description

/** নোটিফিকেশন ও ডায়ালগের জন্য এক লাইনের সংক্ষিপ্ত লেখা */
fun Reminder.shortLabel(): String =
    mainText().lineSequence().map { it.trim() }.firstOrNull { it.isNotEmpty() }.orEmpty()

/** অ্যালার্ম নোটিফিকেশনের বিবরণ অংশ */
fun Reminder.alarmBody(): String =
    if (title.isNotBlank()) description
    else description.lines().drop(1).joinToString("\n").trim()
