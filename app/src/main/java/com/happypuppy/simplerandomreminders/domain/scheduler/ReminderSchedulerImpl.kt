package com.happypuppy.simplerandomreminders.domain.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import android.util.Log
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.notification.ReminderAlarmReceiver
import dagger.hilt.android.qualifiers.ApplicationContext
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.math.abs

@Singleton
class ReminderSchedulerImpl @Inject constructor(
    @ApplicationContext private val context: Context,
    private val reminderRepository: ReminderRepository,
) : ReminderScheduler {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    private fun canScheduleExactAlarms(): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val can = alarmManager.canScheduleExactAlarms()
            if (!can) {
                Log.w(TAG, "Exact alarm permission not granted, skipping scheduling")
            }
            return can
        }
        return true
    }

    override suspend fun scheduleReminder(reminder: Reminder) {
        if (!reminder.isActive) return
        if (!canScheduleExactAlarms()) return

        val today = LocalDate.now()
        val todayDayOfWeek = today.dayOfWeek

        if (!reminder.activeDays.contains(todayDayOfWeek)) return

        val times = RandomTimeGenerator.generate(
            startMinutes = reminder.timeWindowStartMinutes,
            endMinutes = reminder.timeWindowEndMinutes,
            count = reminder.frequencyPerDay,
        )

        val now = LocalDateTime.now()

        times.forEachIndexed { index, minuteOfDay ->
            val scheduledTime = today.atStartOfDay()
                .plusMinutes(minuteOfDay.toLong())

            if (scheduledTime.isAfter(now)) {
                val millis = scheduledTime
                    .atZone(ZoneId.systemDefault())
                    .toInstant()
                    .toEpochMilli()

                val requestCode = generateRequestCode(reminder.id, today.dayOfYear, index)
                scheduleExactAlarm(reminder.id, requestCode, millis)
            }
        }
    }

    override suspend fun cancelReminder(reminder: Reminder) {
        // Cancel up to 9 possible alarms for today
        val today = LocalDate.now()
        for (index in 0 until 9) {
            val requestCode = generateRequestCode(reminder.id, today.dayOfYear, index)
            val intent = createAlarmIntent(reminder.id)
            val pendingIntent = PendingIntent.getBroadcast(
                context,
                requestCode,
                intent,
                PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
            )
            if (pendingIntent != null) {
                alarmManager.cancel(pendingIntent)
                pendingIntent.cancel()
            }
        }
    }

    override suspend fun rescheduleAllReminders() {
        val reminders = reminderRepository.getActiveReminders()
        reminders.forEach { scheduleReminder(it) }
        scheduleDailyReschedule()
    }

    override fun scheduleDailyReschedule() {
        if (!canScheduleExactAlarms()) return
        val tomorrow = LocalDate.now().plusDays(1)
        val rescheduleTime = tomorrow.atStartOfDay()
            .plusMinutes(1) // 00:01
            .atZone(ZoneId.systemDefault())
            .toInstant()
            .toEpochMilli()

        val intent = Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_DAILY_RESCHEDULE
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            DAILY_RESCHEDULE_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            rescheduleTime,
            pendingIntent,
        )
    }

    private fun scheduleExactAlarm(reminderId: Long, requestCode: Int, timeMillis: Long) {
        val intent = createAlarmIntent(reminderId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        alarmManager.setExactAndAllowWhileIdle(
            AlarmManager.RTC_WAKEUP,
            timeMillis,
            pendingIntent,
        )
    }

    private fun createAlarmIntent(reminderId: Long): Intent =
        Intent(context, ReminderAlarmReceiver::class.java).apply {
            action = ReminderAlarmReceiver.ACTION_SHOW_REMINDER
            putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
        }

    companion object {
        private const val TAG = "ReminderScheduler"
        private const val DAILY_RESCHEDULE_REQUEST_CODE = Int.MAX_VALUE - 1

        fun generateRequestCode(reminderId: Long, dayOfYear: Int, index: Int): Int =
            abs((reminderId * 10000 + dayOfYear * 10 + index).hashCode() % (Int.MAX_VALUE - 10))
    }
}
