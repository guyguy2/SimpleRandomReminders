package com.happypuppy.simplerandomreminders.data.repository

import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolWithCount
import com.happypuppy.simplerandomreminders.domain.model.QuoteShuffleState
import kotlinx.coroutines.flow.Flow

interface QuoteRepository {
    fun getAllQuotes(): Flow<List<Quote>>
    suspend fun getAllQuotesOnce(): List<Quote>
    fun getQuotesByCategory(category: String): Flow<List<Quote>>
    suspend fun getQuotesByCategoryOnce(category: String): List<Quote>
    fun getCategories(): Flow<List<String>>
    fun searchQuotes(query: String): Flow<List<Quote>>
    fun searchQuotesInCategory(category: String, query: String): Flow<List<Quote>>

    fun getAllPools(): Flow<List<QuotePool>>
    fun getPoolsWithCounts(): Flow<List<QuotePoolWithCount>>
    suspend fun getAllPoolsOnce(): List<QuotePool>
    suspend fun getPoolById(id: String): QuotePool?
    suspend fun upsertPool(pool: QuotePool)
    suspend fun installOrReplacePool(pool: QuotePool, quotes: List<Quote>)
    suspend fun deletePoolWithQuotes(poolId: String)

    suspend fun insertQuote(quote: Quote): Long
    suspend fun updateQuote(quote: Quote)
    suspend fun deleteQuote(quoteId: Long)
    suspend fun seedQuotes(quotes: List<Quote>)
    suspend fun replaceQuotes(quotes: List<Quote>)
    suspend fun replaceQuotesInCategory(category: String, quotes: List<Quote>)
    suspend fun getQuoteCount(): Int
    suspend fun getRandomQuote(category: String? = null): Quote?

    suspend fun getShuffleState(reminderId: Long): QuoteShuffleState?
    suspend fun saveShuffleState(state: QuoteShuffleState)
    suspend fun clearShuffleStateForPool(poolCategory: String)
}
