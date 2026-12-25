package com.happypuppy.simplerandomreminders.notification

import android.app.AlarmManager
import android.content.Intent
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class BootReceiverTest {

    @Test
    fun `isRescheduleAction returns true for all supported reschedule broadcasts`() {
        val supported = listOf(
            Intent.ACTION_BOOT_COMPLETED,
            Intent.ACTION_MY_PACKAGE_REPLACED,
            Intent.ACTION_TIMEZONE_CHANGED,
            Intent.ACTION_TIME_CHANGED,
            "android.intent.action.TIME_SET",
            AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED,
        )
        supported.forEach { action ->
            assertTrue("Expected reschedule action to be accepted: $action", BootReceiver.isRescheduleAction(action))
        }
    }

    @Test
    fun `isRescheduleAction returns false for unknown, blank, or null actions`() {
        assertFalse(BootReceiver.isRescheduleAction(null))
        assertFalse(BootReceiver.isRescheduleAction(""))
        assertFalse(BootReceiver.isRescheduleAction("com.happypuppy.simplerandomreminders.UNKNOWN"))
        assertFalse(BootReceiver.isRescheduleAction(Intent.ACTION_MAIN))
    }
}
