package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler

/**
 * Records [scheduleReminder] / [cancelReminder] invocations so tests can assert that the
 * ViewModel scheduled (or didn't schedule) exactly what it claimed to.
 */
class FakeReminderScheduler : ReminderScheduler {

    val scheduled = mutableListOf<Reminder>()
    val cancelled = mutableListOf<Reminder>()
    var rescheduleAllCount = 0
    var ensureScheduledCount = 0
    var dailyRescheduleCount = 0

    override suspend fun scheduleReminder(reminder: Reminder) {
        scheduled += reminder
    }

    override suspend fun cancelReminder(reminder: Reminder) {
        cancelled += reminder
    }

    override suspend fun rescheduleAllReminders() {
        rescheduleAllCount++
    }

    override suspend fun ensureRemindersScheduled() {
        ensureScheduledCount++
    }

    override fun scheduleDailyReschedule() {
        dailyRescheduleCount++
    }
}
