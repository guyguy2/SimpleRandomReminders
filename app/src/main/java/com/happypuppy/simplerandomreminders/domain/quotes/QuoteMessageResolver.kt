package com.happypuppy.simplerandomreminders.domain.quotes

import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.quotes.BundledQuotesLoader
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import kotlinx.coroutines.flow.first
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Resolves the notification body for a [Reminder]. Static reminders return [Reminder.message]
 * unchanged; rotating-quote reminders pull a fresh random quote from the bundled library
 * (seeding or refreshing Room on demand whenever bundled quote packs are newer).
 */
@Singleton
class QuoteMessageResolver @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val preferencesDataStore: PreferencesDataSource,
    private val bundledQuotesLoader: BundledQuotesLoader,
) {
    suspend fun resolveNotificationMessage(reminder: Reminder): String =
        resolveForQuoteCategory(
            quoteCategory = reminder.quoteCategory,
            fallbackMessage = reminder.message,
        )

    suspend fun resolveForQuoteCategory(
        quoteCategory: String?,
        fallbackMessage: String,
    ): String {
        if (quoteCategory.isNullOrBlank()) return fallbackMessage

        val prefs = preferencesDataStore.preferences.first()
        val targetVersion = bundledQuotesLoader.packVersion
        if (prefs.quotesPackVersion < targetVersion || quoteRepository.getQuoteCount() == 0) {
            val bundled = bundledQuotesLoader.loadBundledQuotes()
            if (bundled.isNotEmpty()) {
                quoteRepository.replaceQuotes(bundled)
                preferencesDataStore.setQuotesPackVersion(targetVersion)
            }
        }

        val queryCategory = if (quoteCategory == QuotePoolCategory.ALL) null else quoteCategory
        val quote = quoteRepository.getRandomQuote(queryCategory) ?: return fallbackMessage
        return formatQuote(quote)
    }

    companion object {
        fun formatQuote(quote: Quote): String {
            val author = quote.author.trim()
            return if (author.isBlank() || author.equals("Unknown", ignoreCase = true)) {
                "\u201C${quote.text}\u201D"
            } else {
                "\u201C${quote.text}\u201D \u2014 $author"
            }
        }
    }
}
