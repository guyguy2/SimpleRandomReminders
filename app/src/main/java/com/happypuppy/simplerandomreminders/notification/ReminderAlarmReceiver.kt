package com.happypuppy.simplerandomreminders.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.scheduler.ReminderScheduler
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import javax.inject.Inject

@AndroidEntryPoint
class ReminderAlarmReceiver : BroadcastReceiver() {

    @Inject lateinit var reminderRepository: ReminderRepository
    @Inject lateinit var notificationManager: ReminderNotificationManager
    @Inject lateinit var reminderScheduler: ReminderScheduler

    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                when (intent.action) {
                    ACTION_SHOW_REMINDER -> {
                        val reminderId = intent.getLongExtra(EXTRA_REMINDER_ID, -1)
                        if (reminderId != -1L) {
                            val reminder = reminderRepository.getReminderById(reminderId)
                            if (reminder != null && reminder.isActive) {
                                notificationManager.showNotification(reminder)
                            }
                        }
                    }
                    ACTION_DAILY_RESCHEDULE -> {
                        reminderScheduler.rescheduleAllReminders()
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }

    companion object {
        const val ACTION_SHOW_REMINDER = "com.happypuppy.simplerandomreminders.SHOW_REMINDER"
        const val ACTION_DAILY_RESCHEDULE = "com.happypuppy.simplerandomreminders.DAILY_RESCHEDULE"
        const val EXTRA_REMINDER_ID = "extra_reminder_id"
    }
}
