package com.happypuppy.simplerandomreminders.domain.scheduler

import com.happypuppy.simplerandomreminders.domain.model.Reminder

interface ReminderScheduler {
    suspend fun scheduleReminder(reminder: Reminder)
    suspend fun cancelReminder(reminder: Reminder)
    suspend fun rescheduleAllReminders()

    /**
     * Ensures today's alarms and the midnight daily reschedule are armed without
     * reshuffling already-scheduled reminders on app launch or configuration change.
     */
    suspend fun ensureRemindersScheduled()

    fun scheduleDailyReschedule()
}
