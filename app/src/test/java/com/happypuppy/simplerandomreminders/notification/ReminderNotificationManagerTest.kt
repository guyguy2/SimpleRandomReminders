package com.happypuppy.simplerandomreminders.notification

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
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

    @Test
    fun `isAllowedSoundUri accepts content and android resource schemes`() {
        assertTrue(ReminderNotificationManager.isAllowedSoundUri("content://settings/system/notification_sound"))
        assertTrue(ReminderNotificationManager.isAllowedSoundUri("  CONTENT://media/internal/audio/media/42  "))
        assertTrue(
            ReminderNotificationManager.isAllowedSoundUri(
                "android.resource://com.happypuppy.simplerandomreminders/raw/chime",
            ),
        )
        assertTrue(
            ReminderNotificationManager.isAllowedSoundUri(
                "ANDROID.RESOURCE://com.happypuppy.simplerandomreminders/2131230720",
            ),
        )
    }

    @Test
    fun `isAllowedSoundUri rejects disallowed, blank, and malformed URIs`() {
        val rejected = listOf(
            null,
            "",
            "   ",
            "file:///sdcard/ringtone.mp3",
            "http://example.com/sound.ogg",
            "https://example.com/sound.ogg",
            "javascript:alert(1)",
            "not-a-uri",
            "://missing-scheme",
            "content:",
            "content://",
            "content://   ",
            "android.resource:",
            "android.resource://",
        )
        rejected.forEach { uri ->
            assertFalse("Expected rejected URI: $uri", ReminderNotificationManager.isAllowedSoundUri(uri))
        }
    }

    @Test
    fun `channelIdForSoundUri is deterministic and trims whitespace for allowed URIs`() {
        val uriA = "content://media/internal/audio/media/10"
        val uriB = "android.resource://com.happypuppy.simplerandomreminders/raw/bell"

        val idA1 = ReminderNotificationManager.channelIdForSoundUri(uriA)
        val idA2 = ReminderNotificationManager.channelIdForSoundUri("  $uriA  ")
        val idB = ReminderNotificationManager.channelIdForSoundUri(uriB)

        assertTrue(idA1.startsWith(ReminderNotificationManager.CUSTOM_SOUND_CHANNEL_PREFIX))
        assertTrue(idB.startsWith(ReminderNotificationManager.CUSTOM_SOUND_CHANNEL_PREFIX))
        assertEquals(idA1, idA2)
        assertNotEquals(idA1, idB)
    }

    @Test
    fun `channelIdForSoundUri falls back to default channel for null, blank, or disallowed URIs`() {
        assertEquals(
            ReminderNotificationManager.CHANNEL_ID,
            ReminderNotificationManager.channelIdForSoundUri(null),
        )
        assertEquals(
            ReminderNotificationManager.CHANNEL_ID,
            ReminderNotificationManager.channelIdForSoundUri("   "),
        )
        assertEquals(
            ReminderNotificationManager.CHANNEL_ID,
            ReminderNotificationManager.channelIdForSoundUri("file:///sdcard/sound.mp3"),
        )
        assertEquals(
            ReminderNotificationManager.CHANNEL_ID,
            ReminderNotificationManager.channelIdForSoundUri("http://example.com/sound.mp3"),
        )
        assertEquals(
            ReminderNotificationManager.CHANNEL_ID,
            ReminderNotificationManager.channelIdForSoundUri("content://"),
        )
    }

    @Test
    fun `staleSoundChannelIds returns only unused custom sound channels`() {
        val activeUri = "content://media/internal/audio/media/10"
        val staleUri1 = "content://media/internal/audio/media/99"
        val staleUri2 = "android.resource://com.happypuppy.simplerandomreminders/raw/old"

        val activeChannelId = ReminderNotificationManager.channelIdForSoundUri(activeUri)
        val staleChannelId1 = ReminderNotificationManager.channelIdForSoundUri(staleUri1)
        val staleChannelId2 = ReminderNotificationManager.channelIdForSoundUri(staleUri2)

        val existingIds = listOf(
            ReminderNotificationManager.CHANNEL_ID,
            "unrelated_channel",
            activeChannelId,
            staleChannelId1,
            staleChannelId2,
        )
        val stale = ReminderNotificationManager.staleSoundChannelIds(
            existingChannelIds = existingIds,
            activeSoundUris = listOf(activeUri, null, "file:///disallowed/sound.mp3"),
        )

        assertEquals(listOf(staleChannelId1, staleChannelId2), stale)
    }
}
