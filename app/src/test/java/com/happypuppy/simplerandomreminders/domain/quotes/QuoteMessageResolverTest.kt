package com.happypuppy.simplerandomreminders.domain.quotes

import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.fake.FakeBundledQuotesLoader
import com.happypuppy.simplerandomreminders.fake.FakePreferencesDataSource
import com.happypuppy.simplerandomreminders.fake.FakeQuoteRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoteMessageResolverTest {

    private val quoteRepo = FakeQuoteRepository()
    private val prefs = FakePreferencesDataSource()
    private val bundled = listOf(
        Quote(text = "Start where you are.", author = "Arthur Ashe", category = QuotePoolCategory.MOTIVATION),
        Quote(text = "Breathe deeply.", author = "Unknown", category = QuotePoolCategory.MINDFULNESS),
    )

    private fun resolver() = QuoteMessageResolver(
        quoteRepository = quoteRepo,
        preferencesDataStore = prefs,
        bundledQuotesLoader = FakeBundledQuotesLoader(bundled),
    )

    @Test
    fun `static reminder returns its own message without touching quote repository`() = runTest {
        val reminder = Reminder(message = "Drink water", quoteCategory = null)

        val resolved = resolver().resolveNotificationMessage(reminder)

        assertEquals("Drink water", resolved)
        assertTrue(quoteRepo.seedCalls.isEmpty())
    }

    @Test
    fun `rotating quote auto-seeds quotes on demand and formats with author`() = runTest {
        val reminder = Reminder(message = "Quote of the Day", quoteCategory = QuotePoolCategory.ALL)

        val resolved = resolver().resolveNotificationMessage(reminder)

        assertEquals("\u201CStart where you are.\u201D \u2014 Arthur Ashe", resolved)
        assertEquals(1, quoteRepo.seedCalls.size)
        assertTrue(prefs.preferences.first().quotesSeeded)
    }

    @Test
    fun `rotating quote filters by category and omits Unknown author`() = runTest {
        val reminder = Reminder(message = "Mindful Moment", quoteCategory = QuotePoolCategory.MINDFULNESS)

        val resolved = resolver().resolveNotificationMessage(reminder)

        assertEquals("\u201CBreathe deeply.\u201D", resolved)
    }

    @Test
    fun `falls back to reminder message when category has no quotes`() = runTest {
        val reminder = Reminder(message = "Gratitude", quoteCategory = QuotePoolCategory.GRATITUDE)

        val resolved = resolver().resolveNotificationMessage(reminder)

        assertEquals("Gratitude", resolved)
    }
}
