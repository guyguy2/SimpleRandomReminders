package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.domain.model.Quote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.map

/**
 * In-memory fake of [QuoteRepository]. Seeds assign auto-increment ids when [Quote.id] is 0.
 */
class FakeQuoteRepository : QuoteRepository {

    private val store = MutableStateFlow<List<Quote>>(emptyList())
    private var nextId = 1L

    /** Quotes passed to [seedQuotes], in call order (for asserting seed-once behaviour). */
    val seedCalls = mutableListOf<List<Quote>>()

    /** Quotes passed to [replaceQuotes], in call order (for asserting atomic pack refresh). */
    val replaceCalls = mutableListOf<List<Quote>>()

    fun seed(quotes: List<Quote>) {
        val seeded = quotes.map { if (it.id == 0L) it.copy(id = nextId++) else it }
        nextId = maxOf(nextId, (seeded.maxOfOrNull { it.id } ?: 0L) + 1)
        store.value = seeded
    }

    fun currentQuotes(): List<Quote> = store.value

    override fun getAllQuotes(): Flow<List<Quote>> = store

    override fun getQuotesByCategory(category: String): Flow<List<Quote>> =
        store.map { list -> list.filter { it.category == category } }

    override fun getCategories(): Flow<List<String>> =
        store.map { list -> list.map { it.category }.distinct().sorted() }

    override fun searchQuotes(query: String): Flow<List<Quote>> =
        store.map { list ->
            list.filter {
                it.text.contains(query, ignoreCase = true) ||
                    it.author.contains(query, ignoreCase = true)
            }
        }

    override suspend fun seedQuotes(quotes: List<Quote>) {
        seedCalls += quotes
        val assigned = quotes.map { if (it.id == 0L) it.copy(id = nextId++) else it }
        nextId = maxOf(nextId, (assigned.maxOfOrNull { it.id } ?: 0L) + 1)
        store.value = store.value + assigned
    }

    override suspend fun replaceQuotes(quotes: List<Quote>) {
        replaceCalls += quotes
        val assigned = quotes.map { if (it.id == 0L) it.copy(id = nextId++) else it }
        nextId = maxOf(nextId, (assigned.maxOfOrNull { it.id } ?: 0L) + 1)
        store.value = assigned
    }

    override suspend fun getQuoteCount(): Int = store.value.size

    override suspend fun getRandomQuote(category: String?): Quote? {
        val pool = if (category.isNullOrBlank()) {
            store.value
        } else {
            store.value.filter { it.category == category }
        }
        return pool.firstOrNull()
    }
}
