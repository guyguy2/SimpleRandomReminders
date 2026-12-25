package com.happypuppy.simplerandomreminders.util

import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayInputStream
import java.time.DayOfWeek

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

    @Test
    fun `readBoundedUtf8 reads streams within and at exact byte limit`() {
        val text = "hello utf8 \u00E9"
        val bytes = text.toByteArray(Charsets.UTF_8)

        val underLimit = JsonBackupManager.readBoundedUtf8(ByteArrayInputStream(bytes), maxBytes = bytes.size + 10)
        val atLimit = JsonBackupManager.readBoundedUtf8(ByteArrayInputStream(bytes), maxBytes = bytes.size)

        assertEquals(text, underLimit)
        assertEquals(text, atLimit)
    }

    @Test
    fun `readBoundedUtf8 throws IllegalArgumentException when stream exceeds byte limit`() {
        val oversized = ByteArray(17) { 'a'.code.toByte() }

        assertThrows(IllegalArgumentException::class.java) {
            JsonBackupManager.readBoundedUtf8(ByteArrayInputStream(oversized), maxBytes = 16)
        }
    }

    @Test
    fun `decodeFullBackup rejects oversized raw json string`() {
        val oversized = " ".repeat(JsonBackupManager.MAX_IMPORT_BYTES + 1)

        assertThrows(IllegalArgumentException::class.java) {
            JsonBackupManager.decodeFullBackup(oversized)
        }
    }

    @Test
    fun `decodeFullBackup rejects backups exceeding max reminders`() {
        val items = (1..(JsonBackupManager.MAX_BACKUP_REMINDERS + 1)).joinToString(",") { idx ->
            """{"message":"m$idx","colorHex":"#00897B","isActive":true,"frequencyPerDay":1,"timeWindowStartMinutes":540,"timeWindowEndMinutes":1260,"activeDays":[1]}"""
        }
        val json = """{"version":2,"reminders":[$items]}"""

        assertThrows(IllegalArgumentException::class.java) {
            JsonBackupManager.decodeFullBackup(json)
        }
    }

    @Test
    fun `decodeFullBackup rejects backups exceeding max custom pools`() {
        val pools = (1..(JsonBackupManager.MAX_BACKUP_CUSTOM_POOLS + 1)).joinToString(",") { idx ->
            """{"id":"custom_$idx","name":"Pool $idx"}"""
        }
        val json = """{"version":2,"reminders":[],"customPools":[$pools]}"""

        assertThrows(IllegalArgumentException::class.java) {
            JsonBackupManager.decodeFullBackup(json)
        }
    }

    @Test
    fun `decodeFullBackup rejects backups exceeding max custom quotes`() {
        val quotes = (1..(JsonBackupManager.MAX_BACKUP_CUSTOM_QUOTES + 1)).joinToString(",") { idx ->
            """{"text":"q$idx","category":"custom_a"}"""
        }
        val json = """{"version":2,"reminders":[],"customPools":[{"id":"custom_a","name":"A"}],"customQuotes":[$quotes]}"""

        assertThrows(IllegalArgumentException::class.java) {
            JsonBackupManager.decodeFullBackup(json)
        }
    }

    @Test
    fun `decodeFullBackup clamps out-of-range frequencyPerDay to 1 through 9`() {
        val json = """
            {
              "version": 2,
              "reminders": [
                {"message": "zero", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 0, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1]},
                {"message": "neg", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": -5, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1]},
                {"message": "high", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 999, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1]},
                {"message": "ok", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 5, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1]}
              ]
            }
        """.trimIndent()

        val decoded = JsonBackupManager.decodeFullBackup(json)

        assertEquals(listOf(1, 1, 9, 5), decoded.reminders.map { it.frequencyPerDay })
    }

    @Test
    fun `decodeFullBackup falls back to default time window for invalid ranges`() {
        val json = """
            {
              "version": 2,
              "reminders": [
                {"message": "neg-start", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": -10, "timeWindowEndMinutes": 500, "activeDays": [1]},
                {"message": "over-end", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 500, "timeWindowEndMinutes": 2000, "activeDays": [1]},
                {"message": "equal", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 800, "timeWindowEndMinutes": 800, "activeDays": [1]},
                {"message": "inverted", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 900, "timeWindowEndMinutes": 600, "activeDays": [1]},
                {"message": "valid", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 480, "timeWindowEndMinutes": 1020, "activeDays": [1]}
              ]
            }
        """.trimIndent()

        val decoded = JsonBackupManager.decodeFullBackup(json)

        assertEquals(
            listOf(540 to 1260, 540 to 1260, 540 to 1260, 540 to 1260, 480 to 1020),
            decoded.reminders.map { it.timeWindowStartMinutes to it.timeWindowEndMinutes },
        )
    }

    @Test
    fun `decodeFullBackup strips unsafe notificationSoundUri and preserves content and resource URIs`() {
        val json = """
            {
              "version": 2,
              "reminders": [
                {"message": "file", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1], "notificationSoundUri": "file:///sdcard/alarm.mp3"},
                {"message": "http", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1], "notificationSoundUri": "http://example.com/sound.mp3"},
                {"message": "blank", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1], "notificationSoundUri": "   "},
                {"message": "empty-content", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1], "notificationSoundUri": "content://"},
                {"message": "content", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1], "notificationSoundUri": "  content://media/internal/audio/media/42  "},
                {"message": "res", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1], "notificationSoundUri": "android.resource://com.happypuppy.simplerandomreminders/raw/chime"}
              ]
            }
        """.trimIndent()

        val decoded = JsonBackupManager.decodeFullBackup(json)

        assertNull(decoded.reminders[0].notificationSoundUri)
        assertNull(decoded.reminders[1].notificationSoundUri)
        assertNull(decoded.reminders[2].notificationSoundUri)
        assertNull(decoded.reminders[3].notificationSoundUri)
        assertEquals("content://media/internal/audio/media/42", decoded.reminders[4].notificationSoundUri)
        assertEquals(
            "android.resource://com.happypuppy.simplerandomreminders/raw/chime",
            decoded.reminders[5].notificationSoundUri,
        )
    }

    @Test
    fun `decodeFullBackup filters invalid activeDays and defaults empty set to all seven days`() {
        val json = """
            {
              "version": 2,
              "reminders": [
                {"message": "mixed", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [0, 1, 9, 5]},
                {"message": "empty", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": []},
                {"message": "only-invalid", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [0, 8, -2]}
              ]
            }
        """.trimIndent()

        val decoded = JsonBackupManager.decodeFullBackup(json)

        assertEquals(setOf(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), decoded.reminders[0].activeDays)
        assertEquals(DayOfWeek.entries.toSet(), decoded.reminders[1].activeDays)
        assertEquals(DayOfWeek.entries.toSet(), decoded.reminders[2].activeDays)
    }

    @Test
    fun `decodeFullBackup filters blank-message reminders and blank action item questions`() {
        val json = """
            {
              "version": 2,
              "reminders": [
                {"message": "", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1]},
                {"message": "   ", "colorHex": "#00897B", "isActive": true, "frequencyPerDay": 3, "timeWindowStartMinutes": 540, "timeWindowEndMinutes": 1260, "activeDays": [1]},
                {
                  "message": "  Hydrate  ",
                  "colorHex": "#00897B",
                  "isActive": true,
                  "frequencyPerDay": 3,
                  "timeWindowStartMinutes": 540,
                  "timeWindowEndMinutes": 1260,
                  "activeDays": [1],
                  "actionItems": [{"question": "   "}, {"question": "  Did you drink water?  "}]
                }
              ]
            }
        """.trimIndent()

        val decoded = JsonBackupManager.decodeFullBackup(json)

        assertEquals(1, decoded.reminders.size)
        assertEquals("Hydrate", decoded.reminders.single().message)
        assertEquals(listOf("Did you drink water?"), decoded.reminders.single().actionItems.map { it.question })
    }

    @Test
    fun `decodeFullBackup rejects reserved built-in and blank custom pool ids and keeps valid ones`() {
        val json = """
            {
              "version": 2,
              "reminders": [],
              "customPools": [
                {"id": "", "name": "Empty ID"},
                {"id": "   ", "name": "Whitespace ID"},
                {"id": "all", "name": "All Override"},
                {"id": "ALL", "name": "All Uppercase"},
                {"id": "stoic", "name": "Stoic Spoof"},
                {"id": "STOIC", "name": "Stoic Upper"},
                {"id": "motivation", "name": "Motivation Spoof"},
                {"id": "custom_blank_name", "name": "   "},
                {"id": "custom_notes", "name": "First Notes"},
                {"id": "custom_notes", "name": "Duplicate Notes"}
              ],
              "customQuotes": [
                {"text": "Injected into stoic", "author": "Bad", "category": "stoic"},
                {"text": "Injected into all", "author": "Bad", "category": "all"},
                {"text": "   ", "author": "Blank", "category": "custom_notes"},
                {"text": "Keep moving.", "author": "Me", "category": "custom_notes"}
              ]
            }
        """.trimIndent()

        val decoded = JsonBackupManager.decodeFullBackup(json)

        assertEquals(1, decoded.customPools.size)
        assertEquals("custom_notes", decoded.customPools.single().id)
        assertEquals("First Notes", decoded.customPools.single().name)
        assertEquals(1, decoded.customQuotes.size)
        assertEquals("Keep moving.", decoded.customQuotes.single().text)
        assertEquals("custom_notes", decoded.customQuotes.single().category)
    }
}
