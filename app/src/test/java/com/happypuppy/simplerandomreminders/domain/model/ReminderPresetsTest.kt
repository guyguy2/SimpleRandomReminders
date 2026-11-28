package com.happypuppy.simplerandomreminders.domain.model

import com.happypuppy.simplerandomreminders.util.isSingleGrapheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ReminderPresetsTest {

    @Test
    fun `all presets have unique ids, valid schedules, and single-grapheme emojis`() {
        val presets = ReminderPresets.all
        assertEquals(10, presets.size)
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
            val emoji = preset.iconEmoji
            assertNotNull("${preset.id} missing iconEmoji", emoji)
            assertTrue("${preset.id} invalid emoji '$emoji'", emoji!!.isNotBlank() && isSingleGrapheme(emoji))
            assertEquals(emoji, preset.toReminder().iconEmoji)
        }
    }

    @Test
    fun `starter presets contain 4 curated defaults including rotating Quote of the Day and Positive Message`() {
        val starters = ReminderPresets.starters
        assertEquals(4, starters.size)
        assertTrue(starters.any { it.id == "quote_of_the_day" && it.quoteCategory == QuotePoolCategory.ALL })
        assertTrue(starters.any { it.id == "drink_water" })
        assertTrue(starters.any { it.id == "work_out" })
        assertTrue(starters.any { it.id == "positive_message" && it.quoteCategory == QuotePoolCategory.POSITIVITY })
    }

    @Test
    fun `stoic wisdom and habits focus presets rotate from their dedicated quote packs`() {
        val stoic = ReminderPresets.findById("stoic_wisdom")
        assertNotNull(stoic)
        assertEquals(QuotePoolCategory.STOIC, stoic!!.quoteCategory)
        assertEquals("\uD83C\uDFDB\uFE0F", stoic.iconEmoji)

        val habits = ReminderPresets.findById("habits_focus")
        assertNotNull(habits)
        assertEquals(QuotePoolCategory.HABITS, habits!!.quoteCategory)
        assertEquals("\uD83C\uDFAF", habits.iconEmoji)
    }
}
