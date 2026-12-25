package com.happypuppy.simplerandomreminders.util

import android.content.ActivityNotFoundException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeLauncherTest {

    @Test
    fun `launchSafely returns true and does not invoke onUnavailable when launch succeeds`() {
        var launched = false
        var unavailableCount = 0

        val result = launchSafely(
            launch = { launched = true },
            onUnavailable = { unavailableCount++ },
        )

        assertTrue(result)
        assertTrue(launched)
        assertEquals(0, unavailableCount)
    }

    @Test
    fun `launchSafely returns false and invokes onUnavailable on ActivityNotFoundException`() {
        var unavailableCount = 0

        val result = launchSafely(
            launch = { throw ActivityNotFoundException("No handler") },
            onUnavailable = { unavailableCount++ },
        )

        assertFalse(result)
        assertEquals(1, unavailableCount)
    }

    @Test
    fun `launchSafely returns false and invokes onUnavailable on SecurityException`() {
        var unavailableCount = 0

        val result = launchSafely(
            launch = { throw SecurityException("Permission denied") },
            onUnavailable = { unavailableCount++ },
        )

        assertFalse(result)
        assertEquals(1, unavailableCount)
    }
}
