package com.happypuppy.simplerandomreminders.domain.quotes

import android.database.sqlite.SQLiteConstraintException
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.QuoteShuffleState
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.random.Random

/**
 * Resolves the notification body for a [Reminder]. Static reminders return [Reminder.message]
 * unchanged; rotating-quote reminders pull a quote from the configured pool (or all installed
 * quotes) using a per-reminder no-repeat shuffle deck.
 */
@Singleton
class QuoteMessageResolver @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val quoteLibraryManager: QuoteLibraryManager,
) {
    suspend fun resolveNotificationMessage(
        reminder: Reminder,
        random: Random = Random.Default,
    ): String = resolveForQuoteCategory(
        quoteCategory = reminder.quoteCategory,
        fallbackMessage = reminder.message,
        reminderId = reminder.id,
        random = random,
    )

    suspend fun resolveForQuoteCategory(
        quoteCategory: String?,
        fallbackMessage: String,
        reminderId: Long = -1L,
        random: Random = Random.Default,
    ): String {
        if (quoteCategory.isNullOrBlank()) return fallbackMessage

        quoteLibraryManager.ensureInitialized()

        val candidates = if (quoteCategory == QuotePoolCategory.ALL) {
            quoteRepository.getAllQuotesOnce()
        } else {
            quoteRepository.getQuotesByCategoryOnce(quoteCategory)
        }
        if (candidates.isEmpty()) return fallbackMessage

        val picked = if (reminderId > 0L) {
            pickWithShuffleDeck(
                reminderId = reminderId,
                poolCategory = quoteCategory,
                candidates = candidates,
                random = random,
            )
        } else {
            candidates[random.nextInt(candidates.size)]
        }
        return formatQuote(picked)
    }

    private suspend fun pickWithShuffleDeck(
        reminderId: Long,
        poolCategory: String,
        candidates: List<Quote>,
        random: Random,
    ): Quote {
        val candidateIds = candidates.map { it.id }.toSet()
        val existingState = quoteRepository.getShuffleState(reminderId)
            ?.takeIf { it.poolCategory == poolCategory }
        val validShown = LinkedHashSet(
            existingState?.shownQuoteIds?.filter { it in candidateIds }.orEmpty(),
        )
        val lastShownId = validShown.lastOrNull()

        val next = selectNextShuffleQuote(
            candidates = candidates,
            shownIds = validShown,
            avoidImmediateRepeatId = lastShownId,
            random = random,
        )
        val updatedShown = if (validShown.size >= candidates.size) {
            linkedSetOf(next.id)
        } else {
            LinkedHashSet(validShown).apply { add(next.id) }
        }
        try {
            quoteRepository.saveShuffleState(
                QuoteShuffleState(
                    reminderId = reminderId,
                    poolCategory = poolCategory,
                    shownQuoteIds = updatedShown,
                    updatedAt = System.currentTimeMillis(),
                ),
            )
        } catch (_: SQLiteConstraintException) {
            // Reminder deleted concurrently.
        }
        return next
    }

    companion object {
        fun selectNextShuffleQuote(
            candidates: List<Quote>,
            shownIds: Set<Long>,
            avoidImmediateRepeatId: Long? = null,
            random: Random = Random.Default,
        ): Quote {
            require(candidates.isNotEmpty()) { "Candidates must not be empty" }
            if (candidates.size == 1) return candidates.first()

            val remaining = candidates.filter { it.id !in shownIds }
            val pool = if (remaining.isNotEmpty()) {
                remaining
            } else {
                candidates.filter { it.id != avoidImmediateRepeatId }.ifEmpty { candidates }
            }
            return pool[random.nextInt(pool.size)]
        }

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
