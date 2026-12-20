package com.happypuppy.simplerandomreminders.domain.quotes

import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePack
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.fake.FakeBundledQuotesLoader
import com.happypuppy.simplerandomreminders.fake.FakePreferencesDataSource
import com.happypuppy.simplerandomreminders.fake.FakeQuoteRepository
import com.happypuppy.simplerandomreminders.fake.FakeReminderRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoteLibraryManagerTest {

    private val stoicPack = QuotePack(
        id = QuotePoolCategory.STOIC,
        name = "Stoic Wisdom",
        description = "Resilience",
        emoji = "\uD83C\uDFDB\uFE0F",
        quotes = listOf(
            Quote(text = "We suffer more in imagination.", author = "Seneca", category = QuotePoolCategory.STOIC),
        ),
    )

    private val habitsPack = QuotePack(
        id = QuotePoolCategory.HABITS,
        name = "Habits & Focus",
        description = "Consistency",
        emoji = "\uD83C\uDFAF",
        quotes = listOf(
            Quote(text = "Show up daily.", author = "James", category = QuotePoolCategory.HABITS),
        ),
    )

    @Test
    fun `fresh install initializes opt-in with zero built-in packs installed even with inactive starter reminder`() = runTest {
        val quoteRepo = FakeQuoteRepository()
        val reminderRepo = FakeReminderRepository()
        reminderRepo.insertReminder(
            Reminder(
                message = "Quote of the Day",
                isActive = false,
                quoteCategory = QuotePoolCategory.ALL,
            ),
        )
        val prefs = FakePreferencesDataSource(UserPreferences(startersSeeded = true))
        val loader = FakeBundledQuotesLoader(packs = listOf(stoicPack, habitsPack))
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, prefs, loader)

        manager.ensureInitialized()

        assertTrue(quoteRepo.currentPools().isEmpty())
        assertTrue(quoteRepo.currentQuotes().isEmpty())
        assertTrue(prefs.preferences.first().quotesOptInMigrated)
    }

    @Test
    fun `pack version bump refreshes only currently installed built-in packs and preserves custom pools`() = runTest {
        val quoteRepo = FakeQuoteRepository()
        val reminderRepo = FakeReminderRepository()
        val prefs = FakePreferencesDataSource(
            UserPreferences(quotesOptInMigrated = true, quotesPackVersion = 1),
        )
        val updatedStoic = stoicPack.copy(
            quotes = listOf(Quote(text = "Updated Seneca quote.", author = "Seneca", category = QuotePoolCategory.STOIC)),
        )
        val loader = FakeBundledQuotesLoader(packs = listOf(updatedStoic, habitsPack))
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, prefs, loader)

        // User installed stoic only, opted out of habits, and created a custom pool.
        manager.installBuiltInPack(QuotePoolCategory.STOIC)
        val custom = manager.createCustomPool("My Notes", "\u2728", "Personal")
        manager.addQuote(custom.id, "Be kind to yourself.", "")

        // Simulate pack version bump.
        prefs.setQuotesOptInMigrated(version = 1)
        manager.ensureInitialized()

        assertEquals(setOf(QuotePoolCategory.STOIC, custom.id), quoteRepo.currentPools().map { it.id }.toSet())
        assertFalse(quoteRepo.currentPools().any { it.id == QuotePoolCategory.HABITS })
        assertEquals("Updated Seneca quote.", quoteRepo.getQuotesByCategoryOnce(QuotePoolCategory.STOIC).single().text)
        assertEquals("Be kind to yourself.", quoteRepo.getQuotesByCategoryOnce(custom.id).single().text)
    }

    @Test
    fun `duplicateBuiltInAsCustom creates editable custom copy`() = runTest {
        val quoteRepo = FakeQuoteRepository()
        val reminderRepo = FakeReminderRepository()
        val prefs = FakePreferencesDataSource(UserPreferences(quotesOptInMigrated = true, quotesPackVersion = 2))
        val loader = FakeBundledQuotesLoader(packs = listOf(stoicPack))
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, prefs, loader)

        val copy = manager.duplicateBuiltInAsCustom(stoicPack)

        assertFalse(copy.isBuiltIn)
        assertTrue(copy.id.startsWith("custom_"))
        assertEquals(1, quoteRepo.getQuotesByCategoryOnce(copy.id).size)
    }

    @Test
    fun `bulkAddQuotes skips duplicates already in pool`() = runTest {
        val quoteRepo = FakeQuoteRepository()
        val reminderRepo = FakeReminderRepository()
        val prefs = FakePreferencesDataSource(UserPreferences(quotesOptInMigrated = true, quotesPackVersion = 2))
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, prefs, FakeBundledQuotesLoader())

        val pool = manager.createCustomPool("Daily", "\u2728", "")
        manager.addQuote(pool.id, "Stay steady", "Marcus")

        val added = manager.bulkAddQuotes(
            pool.id,
            "Stay steady — Marcus\nTake a deep breath\nSmile today - Ada",
        )

        assertEquals(2, added)
        assertEquals(3, quoteRepo.getQuotesByCategoryOnce(pool.id).size)
    }

    @Test
    fun `importOrMergePool merges non-duplicates into existing custom pool by name`() = runTest {
        val quoteRepo = FakeQuoteRepository()
        val reminderRepo = FakeReminderRepository()
        val prefs = FakePreferencesDataSource(UserPreferences(quotesOptInMigrated = true, quotesPackVersion = 2))
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, prefs, FakeBundledQuotesLoader())

        val existing = manager.createCustomPool("Daily Focus", "\uD83C\uDFAF", "Work")
        manager.addQuote(existing.id, "Stay steady", "Marcus")

        val result = manager.importOrMergePool(
            ParsedQuotePoolImport(
                name = "daily focus",
                description = "",
                emoji = "\u2728",
                quotes = listOf(
                    Quote(text = "Stay steady", author = "Marcus", category = ""),
                    Quote(text = "One task at a time.", author = "", category = ""),
                ),
            ),
        )

        assertTrue(result.mergedIntoExisting)
        assertEquals(existing.id, result.pool.id)
        assertEquals(1, result.addedCount)
        assertEquals(2, quoteRepo.getQuotesByCategoryOnce(existing.id).size)
        assertEquals(1, quoteRepo.currentPools().size)
    }

    @Test
    fun `mergeIntoPool merges non-duplicates into custom pool and returns null for built-in or missing`() = runTest {
        val quoteRepo = FakeQuoteRepository()
        val reminderRepo = FakeReminderRepository()
        val prefs = FakePreferencesDataSource(UserPreferences(quotesOptInMigrated = true, quotesPackVersion = 2))
        val loader = FakeBundledQuotesLoader(packs = listOf(stoicPack))
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, prefs, loader)

        manager.installBuiltInPack(QuotePoolCategory.STOIC)
        val custom = manager.createCustomPool("Daily Focus", "\uD83C\uDFAF", "Work")
        manager.addQuote(custom.id, "Stay steady", "Marcus")

        val merged = manager.mergeIntoPool(
            custom.id,
            listOf(
                Quote(text = "Stay steady", author = "Marcus", category = ""),
                Quote(text = "Take a pause.", author = "", category = ""),
            ),
        )
        val builtInResult = manager.mergeIntoPool(
            QuotePoolCategory.STOIC,
            listOf(Quote(text = "Nope", author = "", category = "")),
        )
        val missingResult = manager.mergeIntoPool(
            "missing_pool",
            listOf(Quote(text = "Nope", author = "", category = "")),
        )

        assertTrue(merged != null && merged.mergedIntoExisting)
        assertEquals(1, merged!!.addedCount)
        assertEquals(custom.id, merged.pool.id)
        assertEquals(2, quoteRepo.getQuotesByCategoryOnce(custom.id).size)
        assertEquals(null, builtInResult)
        assertEquals(null, missingResult)
    }
}
