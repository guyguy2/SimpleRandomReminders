package com.happypuppy.simplerandomreminders.util

import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class JsonBackupManagerTest {

    @Test
    fun `encode and decode v2 full backup preserves reminders custom pools quotes and installed packs`() {
        val payload = FullBackupPayload(
            reminders = listOf(
                Reminder(
                    message = "Morning Spark",
                    color = ReminderColor.TEAL,
                    quoteCategory = "custom_morning",
                ),
            ),
            customPools = listOf(
                QuotePool(
                    id = "custom_morning",
                    name = "Morning Fuel",
                    description = "Custom lines",
                    emoji = "\u2600\uFE0F",
                    isBuiltIn = false,
                ),
            ),
            customQuotes = listOf(
                Quote(text = "Start strong.", author = "Me", category = "custom_morning"),
            ),
            installedBuiltInPackIds = listOf("stoic", "gratitude"),
        )

        val encoded = JsonBackupManager.encodeFullBackup(payload)
        val decoded = JsonBackupManager.decodeFullBackup(encoded)

        assertEquals(1, decoded.reminders.size)
        assertEquals("custom_morning", decoded.reminders.first().quoteCategory)
        assertEquals(1, decoded.customPools.size)
        assertEquals("Morning Fuel", decoded.customPools.first().name)
        assertEquals(1, decoded.customQuotes.size)
        assertEquals("Start strong.", decoded.customQuotes.first().text)
        assertEquals(listOf("gratitude", "stoic"), decoded.installedBuiltInPackIds)
    }

    @Test
    fun `decodeFullBackup remains backward compatible with legacy v1 backup`() {
        val legacyJson = """
            {
              "version": 1,
              "reminders": [
                {
                  "message": "Drink water",
                  "colorHex": "#00897B",
                  "isActive": true,
                  "frequencyPerDay": 4,
                  "timeWindowStartMinutes": 540,
                  "timeWindowEndMinutes": 1260,
                  "activeDays": [1, 2, 3, 4, 5]
                }
              ]
            }
        """.trimIndent()

        val decoded = JsonBackupManager.decodeFullBackup(legacyJson)

        assertEquals(1, decoded.reminders.size)
        assertEquals("Drink water", decoded.reminders.first().message)
        assertTrue(decoded.customPools.isEmpty())
        assertTrue(decoded.customQuotes.isEmpty())
        assertTrue(decoded.installedBuiltInPackIds.isEmpty())
    }
}
