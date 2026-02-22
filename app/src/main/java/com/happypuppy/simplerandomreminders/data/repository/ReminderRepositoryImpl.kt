package com.happypuppy.simplerandomreminders.data.repository

import com.happypuppy.simplerandomreminders.data.local.dao.ActionItemDao
import com.happypuppy.simplerandomreminders.data.local.dao.ReminderDao
import com.happypuppy.simplerandomreminders.data.local.entity.toDomain
import com.happypuppy.simplerandomreminders.data.local.entity.toEntity
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class ReminderRepositoryImpl @Inject constructor(
    private val reminderDao: ReminderDao,
    private val actionItemDao: ActionItemDao,
) : ReminderRepository {

    override fun getAllReminders(): Flow<List<Reminder>> =
        reminderDao.getAll().map { entities ->
            entities.map { entity ->
                val actions = actionItemDao.getByReminderIdOnce(entity.id).map { it.toDomain() }
                entity.toDomain(actions)
            }
        }

    override fun searchReminders(query: String): Flow<List<Reminder>> =
        reminderDao.search(query).map { entities ->
            entities.map { entity ->
                val actions = actionItemDao.getByReminderIdOnce(entity.id).map { it.toDomain() }
                entity.toDomain(actions)
            }
        }

    override suspend fun getActiveReminders(): List<Reminder> =
        reminderDao.getActiveReminders().map { entity ->
            val actions = actionItemDao.getByReminderIdOnce(entity.id).map { it.toDomain() }
            entity.toDomain(actions)
        }

    override suspend fun getReminderById(id: Long): Reminder? =
        reminderDao.getById(id)?.let { entity ->
            val actions = actionItemDao.getByReminderIdOnce(entity.id).map { it.toDomain() }
            entity.toDomain(actions)
        }

    override suspend fun insertReminder(reminder: Reminder): Long {
        val id = reminderDao.insert(reminder.toEntity())
        val actionEntities = reminder.actionItems.map { it.copy(reminderId = id).toEntity() }
        if (actionEntities.isNotEmpty()) {
            actionItemDao.insertAll(actionEntities)
        }
        return id
    }

    override suspend fun updateReminder(reminder: Reminder) {
        reminderDao.update(reminder.toEntity())
        actionItemDao.deleteByReminderId(reminder.id)
        val actionEntities = reminder.actionItems.map { it.copy(reminderId = reminder.id).toEntity() }
        if (actionEntities.isNotEmpty()) {
            actionItemDao.insertAll(actionEntities)
        }
    }

    override suspend fun deleteReminder(id: Long) {
        reminderDao.deleteById(id)
    }

    override suspend fun setReminderActive(id: Long, isActive: Boolean) {
        reminderDao.setActive(id, isActive)
    }

    override suspend fun getReminderCount(): Int = reminderDao.count()
}
