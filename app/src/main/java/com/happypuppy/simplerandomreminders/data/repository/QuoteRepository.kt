package com.happypuppy.simplerandomreminders.data.repository

import com.happypuppy.simplerandomreminders.domain.model.Quote
import kotlinx.coroutines.flow.Flow

interface QuoteRepository {
    fun getAllQuotes(): Flow<List<Quote>>
    fun getQuotesByCategory(category: String): Flow<List<Quote>>
    fun getCategories(): Flow<List<String>>
    fun searchQuotes(query: String): Flow<List<Quote>>
    suspend fun seedQuotes(quotes: List<Quote>)
    suspend fun replaceQuotes(quotes: List<Quote>)
    suspend fun getQuoteCount(): Int
    suspend fun getRandomQuote(category: String? = null): Quote?
}
