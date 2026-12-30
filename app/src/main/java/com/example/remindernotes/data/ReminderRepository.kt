package com.example.remindernotes.data

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

/**
 * শুধু লোকাল ডেটাবেস। ফাংশনগুলোর সিগনেচার আগের মতোই, তাই ViewModel/AlarmService বদলাতে হয়নি।
 * পরে PC সিঙ্ক যোগ করলে শুধু এই ক্লাসে remote source জোড়া লাগবে।
 */
class ReminderRepository(
    private val dao: ReminderDao = AppDatabase.instance.reminderDao()
) {
    fun observe(): Flow<List<Reminder>> = dao.observeAll()

    fun add(title: String, description: String, triggerAt: Long, audioPath: String? = null) {
        scope.launch {
            dao.insert(
                Reminder(
                    title = title, description = description,
                    triggerAt = triggerAt, createdAt = System.currentTimeMillis(),
                    audioPath = audioPath
                )
            )
        }
    }

    fun update(id: String, title: String, description: String, triggerAt: Long) {
        scope.launch { dao.update(id, title, description, triggerAt, System.currentTimeMillis()) }
    }

    fun setCompleted(id: String, done: Boolean) {
        scope.launch { dao.setCompleted(id, done) }
    }

    fun snooze(id: String, newTime: Long) {
        scope.launch { dao.snooze(id, newTime) }
    }

    fun delete(id: String) {
        scope.launch { dao.delete(id) }
    }

    /** রিবুটের পর অ্যালার্ম আবার সেট করতে */
    suspend fun pending(): List<Reminder> = dao.pending()

    private companion object {
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    }
}
