package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory fake of [ReminderRepository] for unit tests. Stores reminders in a
 * [MutableStateFlow] so consumers that collect [getAllReminders] / [searchReminders] observe
 * inserts, updates, deletes, and active-toggles immediately. Auto-increments ids on insert
 * starting at 1 — matches Room's [androidx.room.PrimaryKey] `autoGenerate = true` behaviour.
 */
class FakeReminderRepository : ReminderRepository {

    private val store = MutableStateFlow<List<Reminder>>(emptyList())
    private var nextId = 1L
    var failOnWrite: Boolean = false

    fun seed(reminders: List<Reminder>) {
        // Preserve provided ids if non-zero, otherwise assign fresh ones. Advance the id sequence
        // past the highest seeded id so subsequent inserts don't collide.
        val seeded = reminders.map { if (it.id == 0L) it.copy(id = nextId++) else it }
        nextId = maxOf(nextId, (seeded.maxOfOrNull { it.id } ?: 0L) + 1)
        store.value = seeded
    }

    fun currentReminders(): List<Reminder> = store.value

    override fun getAllReminders(): Flow<List<Reminder>> = store

    override fun searchReminders(query: String): Flow<List<Reminder>> =
        store.map { list -> list.filter { it.message.contains(query, ignoreCase = true) } }

    override suspend fun getActiveReminders(): List<Reminder> = store.value.filter { it.isActive }

    override suspend fun getReminderById(id: Long): Reminder? = store.value.firstOrNull { it.id == id }

    override suspend fun insertReminder(reminder: Reminder): Long {
        if (failOnWrite) throw IllegalStateException("Simulated insert failure")
        val id = nextId++
        store.value = store.value + reminder.copy(id = id)
        return id
    }

    override suspend fun updateReminder(reminder: Reminder) {
        if (failOnWrite) throw IllegalStateException("Simulated update failure")
        store.value = store.value.map { if (it.id == reminder.id) reminder else it }
    }

    override suspend fun deleteReminder(id: Long) {
        store.value = store.value.filterNot { it.id == id }
    }

    override suspend fun setReminderActive(id: Long, isActive: Boolean) {
        store.value = store.value.map { if (it.id == id) it.copy(isActive = isActive) else it }
    }

    override suspend fun getReminderCount(): Int = store.value.size
}
