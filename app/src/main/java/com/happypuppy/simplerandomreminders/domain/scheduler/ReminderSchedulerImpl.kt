package com.happypuppy.simplerandomreminders.domain.scheduler

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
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

internal interface AlarmBackend {
    fun canScheduleExactAlarms(): Boolean
    fun hasPendingAlarm(requestCode: Int, action: String, reminderId: Long? = null): Boolean
    fun scheduleExactAlarm(requestCode: Int, timeMillis: Long, action: String, reminderId: Long? = null)
    fun cancelAlarm(requestCode: Int, action: String, reminderId: Long? = null)
}

internal class AndroidAlarmBackend(
    private val context: Context,
) : AlarmBackend {

    private val alarmManager: AlarmManager
        get() = context.getSystemService(AlarmManager::class.java)

    override fun canScheduleExactAlarms(): Boolean {
        val can = alarmManager.canScheduleExactAlarms()
        if (!can) {
            Log.w(TAG, "Exact alarm permission not granted, skipping scheduling")
        }
        return can
    }

    override fun hasPendingAlarm(requestCode: Int, action: String, reminderId: Long?): Boolean {
        val intent = createIntent(action, reminderId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE,
        )
        return pendingIntent != null
    }

    override fun scheduleExactAlarm(
        requestCode: Int,
        timeMillis: Long,
        action: String,
        reminderId: Long?,
    ) {
        val intent = createIntent(action, reminderId)
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        try {
            alarmManager.setExactAndAllowWhileIdle(
                AlarmManager.RTC_WAKEUP,
                timeMillis,
                pendingIntent,
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied", e)
        }
    }

    override fun cancelAlarm(requestCode: Int, action: String, reminderId: Long?) {
        val intent = createIntent(action, reminderId)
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

    private fun createIntent(action: String, reminderId: Long?): Intent =
        Intent(context, ReminderAlarmReceiver::class.java).apply {
            this.action = action
            if (reminderId != null) {
                putExtra(ReminderAlarmReceiver.EXTRA_REMINDER_ID, reminderId)
            }
        }

    private companion object {
        const val TAG = "ReminderScheduler"
    }
}

@Singleton
class ReminderSchedulerImpl internal constructor(
    private val alarmBackend: AlarmBackend,
    private val reminderRepository: ReminderRepository,
    private val todayProvider: () -> LocalDate = { LocalDate.now() },
    private val nowProvider: () -> LocalDateTime = { LocalDateTime.now() },
    private val zoneIdProvider: () -> ZoneId = { ZoneId.systemDefault() },
    private val timeGenerator: (Int, Int, Int) -> List<Int> = { start, end, count ->
        RandomTimeGenerator.generate(start, end, count)
    },
) : ReminderScheduler {

    @Inject
    constructor(
        @ApplicationContext context: Context,
        reminderRepository: ReminderRepository,
    ) : this(
        alarmBackend = AndroidAlarmBackend(context),
        reminderRepository = reminderRepository,
    )

    override suspend fun scheduleReminder(reminder: Reminder) {
        // Cancel existing slots first so re-scheduling is idempotent and never leaves
        // stale alarms behind for indices whose newly generated time is already in the past.
        cancelReminder(reminder)

        if (!reminder.isActive) return
        if (!alarmBackend.canScheduleExactAlarms()) return

        if (
            !alarmBackend.hasPendingAlarm(
                requestCode = DAILY_RESCHEDULE_REQUEST_CODE,
                action = ReminderAlarmReceiver.ACTION_DAILY_RESCHEDULE,
            )
        ) {
            scheduleDailyReschedule()
        }

        val today = todayProvider()
        if (!reminder.activeDays.contains(today.dayOfWeek)) return

        val times = timeGenerator(
            reminder.timeWindowStartMinutes,
            reminder.timeWindowEndMinutes,
            reminder.frequencyPerDay,
        )

        val now = nowProvider()
        val zoneId = zoneIdProvider()

        times.forEachIndexed { index, minuteOfDay ->
            val scheduledTime = today.atStartOfDay()
                .plusMinutes(minuteOfDay.toLong())

            if (scheduledTime.isAfter(now)) {
                val millis = scheduledTime
                    .atZone(zoneId)
                    .toInstant()
                    .toEpochMilli()

                val requestCode = generateRequestCode(reminder.id, today.dayOfYear, index)
                try {
                    alarmBackend.scheduleExactAlarm(
                        requestCode = requestCode,
                        timeMillis = millis,
                        action = ReminderAlarmReceiver.ACTION_SHOW_REMINDER,
                        reminderId = reminder.id,
                    )
                } catch (e: SecurityException) {
                    Log.w(TAG, "Exact alarm denied", e)
                }
            }
        }
    }

    override suspend fun cancelReminder(reminder: Reminder) {
        val today = todayProvider()
        for (index in 0 until MAX_DAILY_ALARMS) {
            val requestCode = generateRequestCode(reminder.id, today.dayOfYear, index)
            alarmBackend.cancelAlarm(
                requestCode = requestCode,
                action = ReminderAlarmReceiver.ACTION_SHOW_REMINDER,
                reminderId = reminder.id,
            )
        }
    }

    override suspend fun rescheduleAllReminders() {
        if (!alarmBackend.canScheduleExactAlarms()) return
        val reminders = reminderRepository.getActiveReminders()
        reminders.forEach { scheduleReminder(it) }
        scheduleDailyReschedule()
    }

    override suspend fun ensureRemindersScheduled() {
        if (!alarmBackend.canScheduleExactAlarms()) return
        val alreadyScheduled = alarmBackend.hasPendingAlarm(
            requestCode = DAILY_RESCHEDULE_REQUEST_CODE,
            action = ReminderAlarmReceiver.ACTION_DAILY_RESCHEDULE,
        )
        if (!alreadyScheduled) {
            rescheduleAllReminders()
        }
    }

    override fun scheduleDailyReschedule() {
        if (!alarmBackend.canScheduleExactAlarms()) return
        val tomorrow = todayProvider().plusDays(1)
        val rescheduleTime = tomorrow.atStartOfDay()
            .plusMinutes(1) // 00:01
            .atZone(zoneIdProvider())
            .toInstant()
            .toEpochMilli()

        try {
            alarmBackend.scheduleExactAlarm(
                requestCode = DAILY_RESCHEDULE_REQUEST_CODE,
                timeMillis = rescheduleTime,
                action = ReminderAlarmReceiver.ACTION_DAILY_RESCHEDULE,
            )
        } catch (e: SecurityException) {
            Log.w(TAG, "Exact alarm denied", e)
        }
    }

    companion object {
        private const val TAG = "ReminderScheduler"
        const val MAX_DAILY_ALARMS = 9
        internal const val DAILY_RESCHEDULE_REQUEST_CODE = Int.MAX_VALUE - 1

        fun generateRequestCode(reminderId: Long, dayOfYear: Int, index: Int): Int =
            abs((reminderId * 10000 + dayOfYear * 10 + index).hashCode() % (Int.MAX_VALUE - 10))
    }
}
