package com.happypuppy.simplerandomreminders.domain.scheduler

import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.fake.FakeReminderRepository
import com.happypuppy.simplerandomreminders.notification.ReminderAlarmReceiver
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneOffset

class ReminderSchedulerImplTest {

    private class FakeAlarmBackend(
        var exactAlarmsAllowed: Boolean = true,
    ) : AlarmBackend {
        val activeAlarms = mutableMapOf<Int, Pair<String, Long>>()
        var scheduleCalls = 0
        var cancelCalls = 0
        var scheduleError: Throwable? = null

        fun reminderAlarms(): Map<Int, Pair<String, Long>> =
            activeAlarms.filterValues { it.first == ReminderAlarmReceiver.ACTION_SHOW_REMINDER }

        override fun canScheduleExactAlarms(): Boolean = exactAlarmsAllowed

        override fun hasPendingAlarm(requestCode: Int, action: String, reminderId: Long?): Boolean =
            activeAlarms[requestCode]?.first == action

        override fun scheduleExactAlarm(
            requestCode: Int,
            timeMillis: Long,
            action: String,
            reminderId: Long?,
        ) {
            scheduleCalls++
            scheduleError?.let { throw it }
            activeAlarms[requestCode] = action to timeMillis
        }

        override fun cancelAlarm(requestCode: Int, action: String, reminderId: Long?) {
            cancelCalls++
            activeAlarms.remove(requestCode)
        }
    }

    private val fixedDate = LocalDate.of(2026, 11, 28) // Saturday
    private val fixedNow = LocalDateTime.of(2026, 11, 28, 12, 0) // 720 min
    private val repo = FakeReminderRepository()
    private val backend = FakeAlarmBackend()

    private fun scheduler(
        generatedTimes: List<Int> = listOf(600, 840, 1080), // 10:00 (past), 14:00, 18:00
    ): ReminderSchedulerImpl = ReminderSchedulerImpl(
        alarmBackend = backend,
        reminderRepository = repo,
        todayProvider = { fixedDate },
        nowProvider = { fixedNow },
        zoneIdProvider = { ZoneOffset.UTC },
        timeGenerator = { _, _, _ -> generatedTimes },
    )

    private fun activeReminder(id: Long = 1L) = Reminder(
        id = id,
        message = "Stretch",
        frequencyPerDay = 3,
        timeWindowStartMinutes = 540,
        timeWindowEndMinutes = 1260,
        activeDays = DayOfWeek.entries.toSet(),
        isActive = true,
    )

    @Test
    fun `scheduleReminder cancels stale slots before scheduling new future times`() = runTest {
        val reminder = activeReminder(id = 4L)
        // First schedule puts alarms at indices 0, 1, 2 (all in the future) and arms daily reschedule.
        scheduler(generatedTimes = listOf(780, 900, 1020)).scheduleReminder(reminder)
        assertEquals(3, backend.reminderAlarms().size)
        assertTrue(
            backend.hasPendingAlarm(
                ReminderSchedulerImpl.DAILY_RESCHEDULE_REQUEST_CODE,
                ReminderAlarmReceiver.ACTION_DAILY_RESCHEDULE,
            ),
        )

        // Second schedule generates index 0 in the past (600) and indices 1, 2 in the future.
        // Without cancel-first, index 0 would stay armed leaving 3 stale/mixed alarms.
        scheduler(generatedTimes = listOf(600, 960, 1140)).scheduleReminder(reminder)

        assertEquals(2, backend.reminderAlarms().size)
        val idx0 = ReminderSchedulerImpl.generateRequestCode(4L, fixedDate.dayOfYear, 0)
        assertFalse(backend.activeAlarms.containsKey(idx0))
    }

    @Test
    fun `scheduleReminder cancels existing alarms when reminder is inactive`() = runTest {
        val reminder = activeReminder(id = 5L)
        val sut = scheduler(generatedTimes = listOf(780, 900))
        sut.scheduleReminder(reminder)
        assertEquals(2, backend.reminderAlarms().size)

        sut.scheduleReminder(reminder.copy(isActive = false))

        assertTrue(backend.reminderAlarms().isEmpty())
    }

    @Test
    fun `scheduleReminder arms daily reschedule alarm when unarmed even on an inactive day`() = runTest {
        // fixedDate is Saturday; a Monday-only active reminder must still arm the midnight reschedule.
        val weekdayOnlyReminder = activeReminder(id = 6L).copy(activeDays = setOf(DayOfWeek.MONDAY))
        val sut = scheduler(generatedTimes = listOf(840, 1080))

        sut.scheduleReminder(weekdayOnlyReminder)

        assertTrue(
            backend.hasPendingAlarm(
                ReminderSchedulerImpl.DAILY_RESCHEDULE_REQUEST_CODE,
                ReminderAlarmReceiver.ACTION_DAILY_RESCHEDULE,
            ),
        )
        assertTrue(backend.reminderAlarms().isEmpty())
    }

    @Test
    fun `scheduleReminder and rescheduleAllReminders swallow SecurityException from alarm backend`() = runTest {
        val reminder = activeReminder(id = 7L)
        repo.seed(listOf(reminder))
        backend.scheduleError = SecurityException("Exact alarm permission revoked")
        val sut = scheduler(generatedTimes = listOf(840, 1080))

        sut.scheduleReminder(reminder)
        sut.rescheduleAllReminders()

        assertTrue(backend.activeAlarms.isEmpty())
        assertTrue(backend.scheduleCalls > 0)
    }

    @Test
    fun `ensureRemindersScheduled schedules active reminders and daily alarm when unarmed`() = runTest {
        repo.seed(listOf(activeReminder(id = 1L)))
        val sut = scheduler(generatedTimes = listOf(840, 1080))

        sut.ensureRemindersScheduled()

        assertTrue(
            backend.hasPendingAlarm(
                ReminderSchedulerImpl.DAILY_RESCHEDULE_REQUEST_CODE,
                ReminderAlarmReceiver.ACTION_DAILY_RESCHEDULE,
            ),
        )
        // 2 reminder alarms + 1 daily reschedule alarm
        assertEquals(3, backend.activeAlarms.size)
    }

    @Test
    fun `ensureRemindersScheduled does not reshuffle when daily alarm is already armed`() = runTest {
        repo.seed(listOf(activeReminder(id = 1L)))
        val sut = scheduler(generatedTimes = listOf(840, 1080))

        sut.ensureRemindersScheduled()
        val callsAfterFirst = backend.scheduleCalls
        val snapshot = backend.activeAlarms.toMap()

        // Simulates Activity recreation / rotation / re-opening the app later today.
        sut.ensureRemindersScheduled()

        assertEquals(callsAfterFirst, backend.scheduleCalls)
        assertEquals(snapshot, backend.activeAlarms)
    }

    @Test
    fun `rescheduleAllReminders always refreshes alarms even when daily alarm is armed`() = runTest {
        repo.seed(listOf(activeReminder(id = 1L)))
        val first = scheduler(generatedTimes = listOf(840, 1080))
        first.ensureRemindersScheduled()
        val firstSnapshot = backend.activeAlarms.toMap()

        // Midnight / boot triggers rescheduleAllReminders with fresh random times.
        val second = scheduler(generatedTimes = listOf(900, 1140))
        second.rescheduleAllReminders()

        assertTrue(firstSnapshot != backend.activeAlarms)
        assertEquals(3, backend.activeAlarms.size)
    }
}
