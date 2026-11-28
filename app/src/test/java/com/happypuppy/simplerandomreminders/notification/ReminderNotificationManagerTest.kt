package com.happypuppy.simplerandomreminders.notification

import org.junit.Assert.assertEquals
import org.junit.Test

class ReminderNotificationManagerTest {

    @Test
    fun `formatNotificationTitle prepends emoji when present`() {
        assertEquals(
            "\uD83D\uDCA7 Simple Random Reminders",
            ReminderNotificationManager.formatNotificationTitle("Simple Random Reminders", "\uD83D\uDCA7"),
        )
        assertEquals(
            "\u2600\uFE0F Positive Message",
            ReminderNotificationManager.formatNotificationTitle("Positive Message", "\u2600\uFE0F"),
        )
    }

    @Test
    fun `formatNotificationTitle returns base title unchanged when emoji is null or blank`() {
        assertEquals(
            "Quote of the Day",
            ReminderNotificationManager.formatNotificationTitle("Quote of the Day", null),
        )
        assertEquals(
            "Quote of the Day",
            ReminderNotificationManager.formatNotificationTitle("Quote of the Day", "   "),
        )
    }
}
