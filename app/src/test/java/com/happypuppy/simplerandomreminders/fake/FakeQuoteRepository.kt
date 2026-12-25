package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolWithCount
import com.happypuppy.simplerandomreminders.domain.model.QuoteShuffleState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map

/**
 * In-memory fake of [QuoteRepository]. Seeds assign auto-increment ids when [Quote.id] is 0.
 */
class FakeQuoteRepository : QuoteRepository {

    private val store = MutableStateFlow<List<Quote>>(emptyList())
    private val pools = MutableStateFlow<List<QuotePool>>(emptyList())
    private val shuffleStates = mutableMapOf<Long, QuoteShuffleState>()
    private var nextId = 1L

    /** Quotes passed to [seedQuotes], in call order. */
    val seedCalls = mutableListOf<List<Quote>>()

    /** Quotes passed to [replaceQuotes], in call order. */
    val replaceCalls = mutableListOf<List<Quote>>()

    /** Optional error thrown by [saveShuffleState] to simulate concurrent DB failures. */
    var saveShuffleStateError: Throwable? = null

    fun seed(quotes: List<Quote>) {
        val seeded = quotes.map { if (it.id == 0L) it.copy(id = nextId++) else it }
        nextId = maxOf(nextId, (seeded.maxOfOrNull { it.id } ?: 0L) + 1)
        store.value = seeded
    }

    fun seedPools(items: List<QuotePool>) {
        pools.value = items
    }

    fun currentQuotes(): List<Quote> = store.value
    fun currentPools(): List<QuotePool> = pools.value

    override fun getAllQuotes(): Flow<List<Quote>> = store

    override suspend fun getAllQuotesOnce(): List<Quote> = store.value

    override fun getQuotesByCategory(category: String): Flow<List<Quote>> =
        store.map { list -> list.filter { it.category == category } }

    override suspend fun getQuotesByCategoryOnce(category: String): List<Quote> =
        store.value.filter { it.category == category }

    override fun getCategories(): Flow<List<String>> =
        store.map { list -> list.map { it.category }.distinct().sorted() }

    override fun searchQuotes(query: String): Flow<List<Quote>> =
        store.map { list ->
            list.filter {
                it.text.contains(query, ignoreCase = true) ||
                    it.author.contains(query, ignoreCase = true)
            }
        }

    override fun searchQuotesInCategory(category: String, query: String): Flow<List<Quote>> =
        store.map { list ->
            list.filter {
                it.category == category &&
                    (it.text.contains(query, ignoreCase = true) || it.author.contains(query, ignoreCase = true))
            }
        }

    override fun getAllPools(): Flow<List<QuotePool>> = pools.map { sortPools(it) }

    override fun getPoolsWithCounts(): Flow<List<QuotePoolWithCount>> =
        combine(pools, store) { poolList, quoteList ->
            val counts = quoteList.groupingBy { it.category }.eachCount()
            sortPools(poolList).map { pool ->
                QuotePoolWithCount(pool = pool, quoteCount = counts[pool.id] ?: 0)
            }
        }

    override suspend fun getAllPoolsOnce(): List<QuotePool> = sortPools(pools.value)

    override suspend fun getPoolById(id: String): QuotePool? = pools.value.firstOrNull { it.id == id }

    override suspend fun upsertPool(pool: QuotePool) {
        pools.value = pools.value.filterNot { it.id == pool.id } + pool
    }

    override suspend fun installOrReplacePool(pool: QuotePool, quotes: List<Quote>) {
        upsertPool(pool)
        replaceQuotesInCategory(pool.id, quotes)
    }

    override suspend fun deletePoolWithQuotes(poolId: String) {
        pools.value = pools.value.filterNot { it.id == poolId }
        store.value = store.value.filterNot { it.category == poolId }
        clearShuffleStateForPool(poolId)
    }

    override suspend fun insertQuote(quote: Quote): Long {
        val assignedId = if (quote.id == 0L) nextId++ else quote.id
        nextId = maxOf(nextId, assignedId + 1)
        store.value = store.value + quote.copy(id = assignedId)
        return assignedId
    }

    override suspend fun updateQuote(quote: Quote) {
        store.value = store.value.map { if (it.id == quote.id) quote else it }
    }

    override suspend fun deleteQuote(quoteId: Long) {
        store.value = store.value.filterNot { it.id == quoteId }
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

    override suspend fun replaceQuotesInCategory(category: String, quotes: List<Quote>) {
        val remaining = store.value.filterNot { it.category == category }
        val assigned = quotes.map {
            val id = if (it.id == 0L) nextId++ else it.id
            nextId = maxOf(nextId, id + 1)
            it.copy(id = id, category = category)
        }
        store.value = remaining + assigned
        clearShuffleStateForPool(category)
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

    override suspend fun getShuffleState(reminderId: Long): QuoteShuffleState? =
        shuffleStates[reminderId]

    override suspend fun saveShuffleState(state: QuoteShuffleState) {
        saveShuffleStateError?.let { throw it }
        shuffleStates[state.reminderId] = state
    }

    override suspend fun clearShuffleStateForPool(poolCategory: String) {
        val keysToRemove = shuffleStates.filterValues { it.poolCategory == poolCategory }.keys.toList()
        keysToRemove.forEach { shuffleStates.remove(it) }
    }

    private fun sortPools(list: List<QuotePool>): List<QuotePool> =
        list.sortedWith(compareBy<QuotePool>({ it.isBuiltIn }, { it.name.lowercase() }))
}
