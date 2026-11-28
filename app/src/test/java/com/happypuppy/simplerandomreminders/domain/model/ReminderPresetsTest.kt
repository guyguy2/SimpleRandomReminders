package com.happypuppy.simplerandomreminders.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPresetsTest {

    @Test
    fun `all presets have unique ids and valid schedules`() {
        val presets = ReminderPresets.all
        assertTrue(presets.size >= 8)
        assertEquals(presets.size, presets.map { it.id }.toSet().size)
        presets.forEach { preset ->
            assertTrue("${preset.id} blank title", preset.title.isNotBlank())
            assertTrue("${preset.id} blank message", preset.message.isNotBlank())
            assertTrue("${preset.id} frequency out of range", preset.frequencyPerDay in 1..9)
            assertTrue(
                "${preset.id} invalid time window",
                preset.timeWindowEndMinutes > preset.timeWindowStartMinutes,
            )
            assertTrue("${preset.id} empty activeDays", preset.activeDays.isNotEmpty())
        }
    }

    @Test
    fun `starter presets contain 4 curated defaults including rotating Quote of the Day`() {
        val starters = ReminderPresets.starters
        assertEquals(4, starters.size)
        assertTrue(starters.any { it.id == "quote_of_the_day" && it.isRotatingQuote })
        assertTrue(starters.any { it.id == "drink_water" })
        assertTrue(starters.any { it.id == "work_out" })
        assertTrue(starters.any { it.id == "positive_message" })
    }
}
