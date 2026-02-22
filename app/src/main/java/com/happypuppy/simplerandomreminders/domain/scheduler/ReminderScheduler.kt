package com.happypuppy.simplerandomreminders.domain.scheduler

import com.happypuppy.simplerandomreminders.domain.model.Reminder

interface ReminderScheduler {
    suspend fun scheduleReminder(reminder: Reminder)
    suspend fun cancelReminder(reminder: Reminder)
    suspend fun rescheduleAllReminders()
    fun scheduleDailyReschedule()
}
