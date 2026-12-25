package com.happypuppy.simplerandomreminders.domain.quotes

import android.database.sqlite.SQLiteConstraintException
import com.happypuppy.simplerandomreminders.data.preferences.UserPreferences
import com.happypuppy.simplerandomreminders.data.quotes.BundledQuotesLoader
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
import kotlin.random.Random

class QuoteMessageResolverTest {

    private val quoteRepo = FakeQuoteRepository()
    private val reminderRepo = FakeReminderRepository()
    private val prefs = FakePreferencesDataSource()
    private val bundledPacks = listOf(
        QuotePack(
            id = QuotePoolCategory.MOTIVATION,
            name = "Motivation",
            description = "Encouragement",
            emoji = "\uD83D\uDE80",
            quotes = listOf(
                Quote(text = "Start where you are.", author = "Arthur Ashe", category = QuotePoolCategory.MOTIVATION),
            ),
        ),
        QuotePack(
            id = QuotePoolCategory.MINDFULNESS,
            name = "Mindfulness",
            description = "Calm",
            emoji = "\uD83C\uDF3F",
            quotes = listOf(
                Quote(text = "Breathe deeply.", author = "Unknown", category = QuotePoolCategory.MINDFULNESS),
            ),
        ),
        QuotePack(
            id = QuotePoolCategory.POSITIVITY,
            name = "Positivity",
            description = "Kindness",
            emoji = "\u2600\uFE0F",
            quotes = listOf(
                Quote(text = "You are enough.", author = "Unknown", category = QuotePoolCategory.POSITIVITY),
            ),
        ),
    )

    private fun resolver(
        preferences: FakePreferencesDataSource = prefs,
    ): QuoteMessageResolver {
        val manager = QuoteLibraryManager(
            quoteRepository = quoteRepo,
            reminderRepository = reminderRepo,
            preferencesDataStore = preferences,
            bundledQuotesLoader = FakeBundledQuotesLoader(packs = bundledPacks),
        )
        return QuoteMessageResolver(
            quoteRepository = quoteRepo,
            quoteLibraryManager = manager,
        )
    }

    @Test
    fun `static reminder returns its own message without touching quote repository`() = runTest {
        val reminder = Reminder(message = "Drink water", quoteCategory = null)

        val resolved = resolver().resolveNotificationMessage(reminder)

        assertEquals("Drink water", resolved)
        assertTrue(quoteRepo.currentPools().isEmpty())
    }

    @Test
    fun `fresh install with no opted-in packs falls back to reminder message`() = runTest {
        val reminder = Reminder(id = 1, message = "Daily Spark", quoteCategory = QuotePoolCategory.ALL)

        val resolved = resolver().resolveNotificationMessage(reminder)

        assertEquals("Daily Spark", resolved)
        assertTrue(quoteRepo.currentPools().isEmpty())
        assertTrue(prefs.preferences.first().quotesOptInMigrated)
    }

    @Test
    fun `existing install with outdated quotesPackVersion migrates and formats with author`() = runTest {
        quoteRepo.seed(listOf(Quote(text = "Legacy v1 quote", author = "Old", category = QuotePoolCategory.MOTIVATION)))
        val legacyPrefs = FakePreferencesDataSource(
            UserPreferences(quotesSeeded = true, quotesPackVersion = 0),
        )
        val reminder = Reminder(id = 1, message = "Positive Message", quoteCategory = QuotePoolCategory.POSITIVITY)

        val resolved = resolver(legacyPrefs).resolveNotificationMessage(reminder)

        assertEquals("\u201CYou are enough.\u201D", resolved)
        assertEquals(3, quoteRepo.currentPools().size)
        assertEquals(BundledQuotesLoader.CURRENT_PACK_VERSION, legacyPrefs.preferences.first().quotesPackVersion)
        assertTrue(legacyPrefs.preferences.first().quotesOptInMigrated)
    }

    @Test
    fun `rotating quote filters by category and formats author or omits Unknown`() = runTest {
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, prefs, FakeBundledQuotesLoader(packs = bundledPacks))
        manager.installBuiltInPack(QuotePoolCategory.MOTIVATION)
        manager.installBuiltInPack(QuotePoolCategory.MINDFULNESS)
        val r = QuoteMessageResolver(quoteRepo, manager)

        val mot = r.resolveNotificationMessage(Reminder(id = 1, message = "Go", quoteCategory = QuotePoolCategory.MOTIVATION))
        val mind = r.resolveNotificationMessage(Reminder(id = 2, message = "Calm", quoteCategory = QuotePoolCategory.MINDFULNESS))

        assertEquals("\u201CStart where you are.\u201D \u2014 Arthur Ashe", mot)
        assertEquals("\u201CBreathe deeply.\u201D", mind)
    }

    @Test
    fun `shuffle deck cycles through every quote before repeating and avoids boundary repeat`() = runTest {
        val optedPrefs = FakePreferencesDataSource(
            UserPreferences(
                quotesOptInMigrated = true,
                quotesPackVersion = BundledQuotesLoader.CURRENT_PACK_VERSION,
            ),
        )
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, optedPrefs, FakeBundledQuotesLoader(packs = bundledPacks))
        val pool = manager.createCustomPool("My Affirmations", "\u2728", "")
        manager.addQuote(pool.id, "One", "")
        manager.addQuote(pool.id, "Two", "")
        manager.addQuote(pool.id, "Three", "")

        val r = QuoteMessageResolver(quoteRepo, manager)
        val reminder = Reminder(id = 42, message = "Affirm", quoteCategory = pool.id)
        val seededRandom = Random(1234)

        val firstCycle = (1..3).map { r.resolveNotificationMessage(reminder, seededRandom) }
        assertEquals(3, firstCycle.toSet().size)

        val nextAfterReset = r.resolveNotificationMessage(reminder, seededRandom)
        assertFalse("Should not immediately repeat last quote of prior cycle", nextAfterReset == firstCycle.last())
    }

    @Test
    fun `resolveNotificationMessage returns formatted quote when saveShuffleState throws SQLiteConstraintException`() = runTest {
        val manager = QuoteLibraryManager(quoteRepo, reminderRepo, prefs, FakeBundledQuotesLoader(packs = bundledPacks))
        manager.installBuiltInPack(QuotePoolCategory.MOTIVATION)
        quoteRepo.saveShuffleStateError = SQLiteConstraintException("FOREIGN KEY constraint failed")
        val r = QuoteMessageResolver(quoteRepo, manager)

        val resolved = r.resolveNotificationMessage(
            Reminder(id = 99, message = "Go", quoteCategory = QuotePoolCategory.MOTIVATION),
        )

        assertEquals("\u201CStart where you are.\u201D \u2014 Arthur Ashe", resolved)
    }
}
