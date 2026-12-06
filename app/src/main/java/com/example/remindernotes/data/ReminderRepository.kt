package com.example.remindernotes.data

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Source
import com.google.firebase.firestore.firestore
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.tasks.await

/**
 * Firestore-এর offline cache ডিফল্ট চালু, তাই লেখা সাথে সাথে snapshot listener-এ দেখা যায়
 * এবং নেট আসলে নিজে sync হয়। লেখার ফাংশনগুলো ইচ্ছা করে await করে না।
 */
class ReminderRepository(
    private val auth: FirebaseAuth = Firebase.auth,
    private val db: FirebaseFirestore = Firebase.firestore
) {
    private fun col(): CollectionReference? =
        auth.currentUser?.uid?.let { db.collection("users").document(it).collection("reminders") }

    private suspend fun ensureSignedIn() {
        if (auth.currentUser == null) auth.signInAnonymously().await()
    }

    /** Real-time stream (অ্যাপ-লেভেল snapshot listener) */
    @OptIn(ExperimentalCoroutinesApi::class)
    fun observe(): Flow<List<Reminder>> =
        flow { ensureSignedIn(); emit(Unit) }.flatMapLatest {
            callbackFlow<List<Reminder>> {
                val c = col()
                if (c == null) {
                    close(IllegalStateException("Not signed in"))
                    return@callbackFlow
                }
                val reg = c.orderBy("triggerAt").addSnapshotListener { snap, err ->
                    if (err != null) {
                        close(err)
                        return@addSnapshotListener
                    }
                    trySend(
                        snap?.documents
                            ?.mapNotNull { d -> d.toObject(Reminder::class.java)?.copy(id = d.id) }
                            .orEmpty()
                    )
                }
                awaitClose { reg.remove() }
            }
        }

    fun add(title: String, description: String, triggerAt: Long) {
        val ref = col()?.document() ?: return
        ref.set(Reminder(ref.id, title, description, triggerAt, false, System.currentTimeMillis()))
            .addOnFailureListener { Log.e(TAG, "add failed", it) }
    }

    fun update(id: String, title: String, description: String, triggerAt: Long) {
        val fields = mutableMapOf<String, Any>(
            "title" to title, "description" to description, "triggerAt" to triggerAt
        )
        if (triggerAt > System.currentTimeMillis()) fields["completed"] = false
        patch(id, fields)
    }

    fun setCompleted(id: String, done: Boolean) = patch(id, mapOf("completed" to done))

    fun snooze(id: String, newTime: Long) =
        patch(id, mapOf("triggerAt" to newTime, "completed" to false))

    fun delete(id: String) {
        col()?.document(id)?.delete()?.addOnFailureListener { Log.e(TAG, "delete failed", it) }
    }

    /** রিবুটের পর অ্যালার্ম আবার সেট করতে (cache থেকে, নেট লাগে না) */
    suspend fun pendingFromCache(): List<Reminder> {
        val c = col() ?: return emptyList()
        return c.whereEqualTo("completed", false).get(Source.CACHE).await().documents
            .mapNotNull { d -> d.toObject(Reminder::class.java)?.copy(id = d.id) }
    }

    private fun patch(id: String, fields: Map<String, Any>) {
        col()?.document(id)?.update(fields)?.addOnFailureListener { Log.e(TAG, "update failed", it) }
    }

    private companion object { const val TAG = "ReminderRepo" }
}
