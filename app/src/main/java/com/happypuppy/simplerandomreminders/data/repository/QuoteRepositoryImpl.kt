package com.happypuppy.simplerandomreminders.data.repository

import com.happypuppy.simplerandomreminders.data.local.dao.QuoteDao
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteEntity
import com.happypuppy.simplerandomreminders.data.local.entity.toDomain
import com.happypuppy.simplerandomreminders.domain.model.Quote
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuoteRepositoryImpl @Inject constructor(
    private val quoteDao: QuoteDao,
) : QuoteRepository {

    override fun getAllQuotes(): Flow<List<Quote>> =
        quoteDao.getAll().map { entities -> entities.map { it.toDomain() } }

    override fun getQuotesByCategory(category: String): Flow<List<Quote>> =
        quoteDao.getByCategory(category).map { entities -> entities.map { it.toDomain() } }

    override fun getCategories(): Flow<List<String>> = quoteDao.getCategories()

    override fun searchQuotes(query: String): Flow<List<Quote>> =
        quoteDao.search(query).map { entities -> entities.map { it.toDomain() } }

    override suspend fun seedQuotes(quotes: List<Quote>) {
        quoteDao.insertAll(quotes.toEntities())
    }

    override suspend fun replaceQuotes(quotes: List<Quote>) {
        quoteDao.replaceAll(quotes.toEntities())
    }

    private fun List<Quote>.toEntities(): List<QuoteEntity> = map { quote ->
        QuoteEntity(
            text = quote.text,
            author = quote.author,
            category = quote.category,
        )
    }

    override suspend fun getQuoteCount(): Int = quoteDao.count()

    override suspend fun getRandomQuote(category: String?): Quote? =
        if (category.isNullOrBlank()) {
            quoteDao.getRandom()?.toDomain()
        } else {
            quoteDao.getRandomByCategory(category)?.toDomain()
        }
}
