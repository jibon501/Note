package com.example.remindernotes.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.remindernotes.alarm.AlarmScheduler
import com.example.remindernotes.alarm.AlarmService
import com.example.remindernotes.data.Reminder
import com.example.remindernotes.data.ReminderRepository
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.retryWhen
import kotlinx.coroutines.flow.stateIn

data class UiState(
    val loading: Boolean = true,
    val due: List<Reminder> = emptyList(),       // অ্যালার্মের সময় পার হয়েছে, এখনো সম্পন্ন হয়নি
    val upcoming: List<Reminder> = emptyList(),  // অ্যালার্ম ভবিষ্যতে
    val notes: List<Reminder> = emptyList(),     // অ্যালার্ম ছাড়া সাধারণ নোট
    val completed: List<Reminder> = emptyList(),
    val error: String? = null
)

class MainViewModel(app: Application) : AndroidViewModel(app) {

    private val repo = ReminderRepository()
    private val error = MutableStateFlow<String?>(null)
    private var scheduledIds = emptySet<String>()

    /** লোকাল ডেটাবেসের live stream; প্রতিটি পরিবর্তনে অ্যালার্ম reconcile হয় */
    private val reminders: StateFlow<List<Reminder>?> = repo.observe()
        .onEach { error.value = null; reconcile(it) }
        .retryWhen { cause, _ ->
            error.value = cause.localizedMessage ?: cause.toString()
            delay(5_000)
            true
        }
        .stateIn(viewModelScope, SharingStarted.Eagerly, null)

    private val ticker = flow {
        while (true) { emit(System.currentTimeMillis()); delay(15_000) }
    }

    val state: StateFlow<UiState> = combine(reminders, ticker, error) { list, now, err ->
        if (list == null) UiState(loading = true, error = err)
        else {
            val open = list.filter { !it.completed }
            UiState(
                loading = false,
                due = open.filter { it.triggerAt in 1L..now },
                upcoming = open.filter { it.triggerAt > now },
                notes = open.filter { it.triggerAt == 0L }.sortedByDescending { it.createdAt },
                completed = list.filter { it.completed }.sortedByDescending { it.createdAt },
                error = err
            )
        }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UiState())

    private fun reconcile(list: List<Reminder>) {
        val ctx = getApplication<Application>()
        val now = System.currentTimeMillis()
        val active = list.filter { !it.completed && it.triggerAt > now }
        active.forEach { AlarmScheduler.schedule(ctx, it) }
        val ids = active.map { it.id }.toSet()
        (scheduledIds - ids).forEach { AlarmScheduler.cancel(ctx, it) }
        scheduledIds = ids
    }

    fun save(existing: Reminder?, title: String, desc: String, triggerAt: Long) {
        if (existing == null) repo.add(title, desc, triggerAt)
        else repo.update(existing.id, title, desc, triggerAt)
    }

    fun toggle(r: Reminder) = repo.setCompleted(r.id, !r.completed)
    fun delete(r: Reminder) = repo.delete(r.id)
    fun snooze(r: Reminder) =
        repo.snooze(r.id, System.currentTimeMillis() + AlarmService.SNOOZE_MINUTES * 60_000L)
}
