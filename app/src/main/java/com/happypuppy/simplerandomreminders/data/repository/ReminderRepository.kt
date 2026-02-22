package com.happypuppy.simplerandomreminders.data.repository

import com.happypuppy.simplerandomreminders.domain.model.Reminder
import kotlinx.coroutines.flow.Flow

interface ReminderRepository {
    fun getAllReminders(): Flow<List<Reminder>>
    fun searchReminders(query: String): Flow<List<Reminder>>
    suspend fun getActiveReminders(): List<Reminder>
    suspend fun getReminderById(id: Long): Reminder?
    suspend fun insertReminder(reminder: Reminder): Long
    suspend fun updateReminder(reminder: Reminder)
    suspend fun deleteReminder(id: Long)
    suspend fun setReminderActive(id: Long, isActive: Boolean)
    suspend fun getReminderCount(): Int
}
