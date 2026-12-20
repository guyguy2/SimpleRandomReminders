package com.happypuppy.simplerandomreminders.data.repository

import com.happypuppy.simplerandomreminders.data.local.dao.QuoteDao
import com.happypuppy.simplerandomreminders.data.local.dao.QuotePoolDao
import com.happypuppy.simplerandomreminders.data.local.dao.QuoteShuffleDao
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteEntity
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteShuffleStateEntity
import com.happypuppy.simplerandomreminders.data.local.entity.toDomain
import com.happypuppy.simplerandomreminders.data.local.entity.toEntity
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolWithCount
import com.happypuppy.simplerandomreminders.domain.model.QuoteShuffleState
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class QuoteRepositoryImpl @Inject constructor(
    private val quoteDao: QuoteDao,
    private val quotePoolDao: QuotePoolDao,
    private val quoteShuffleDao: QuoteShuffleDao,
) : QuoteRepository {

    override fun getAllQuotes(): Flow<List<Quote>> =
        quoteDao.getAll().map { entities -> entities.map { it.toDomain() } }

    override suspend fun getAllQuotesOnce(): List<Quote> =
        quoteDao.getAllOnce().map { it.toDomain() }

    override fun getQuotesByCategory(category: String): Flow<List<Quote>> =
        quoteDao.getByCategory(category).map { entities -> entities.map { it.toDomain() } }

    override suspend fun getQuotesByCategoryOnce(category: String): List<Quote> =
        quoteDao.getByCategoryOnce(category).map { it.toDomain() }

    override fun getCategories(): Flow<List<String>> = quoteDao.getCategories()

    override fun searchQuotes(query: String): Flow<List<Quote>> =
        quoteDao.search(query).map { entities -> entities.map { it.toDomain() } }

    override fun searchQuotesInCategory(category: String, query: String): Flow<List<Quote>> =
        quoteDao.searchInCategory(category, query).map { entities -> entities.map { it.toDomain() } }

    override fun getAllPools(): Flow<List<QuotePool>> =
        quotePoolDao.getAllPools().map { entities -> entities.map { it.toDomain() } }

    override fun getPoolsWithCounts(): Flow<List<QuotePoolWithCount>> =
        combine(
            quotePoolDao.getAllPools(),
            quoteDao.getQuoteCountsByCategory(),
        ) { pools, counts ->
            val countMap = counts.associate { it.category to it.quoteCount }
            pools.map { pool ->
                QuotePoolWithCount(
                    pool = pool.toDomain(),
                    quoteCount = countMap[pool.id] ?: 0,
                )
            }
        }

    override suspend fun getAllPoolsOnce(): List<QuotePool> =
        quotePoolDao.getAllPoolsOnce().map { it.toDomain() }

    override suspend fun getPoolById(id: String): QuotePool? =
        quotePoolDao.getPoolById(id)?.toDomain()

    override suspend fun upsertPool(pool: QuotePool) {
        quotePoolDao.upsert(pool.toEntity())
    }

    override suspend fun installOrReplacePool(pool: QuotePool, quotes: List<Quote>) {
        quotePoolDao.installOrReplacePool(
            pool = pool.toEntity(),
            quotes = quotes.toInsertEntities(pool.id),
        )
        quoteShuffleDao.deleteByPoolCategory(pool.id)
    }

    override suspend fun deletePoolWithQuotes(poolId: String) {
        quotePoolDao.deletePoolWithQuotes(poolId)
        quoteShuffleDao.deleteByPoolCategory(poolId)
    }

    override suspend fun insertQuote(quote: Quote): Long =
        quoteDao.insert(
            QuoteEntity(
                text = quote.text,
                author = quote.author,
                category = quote.category,
            ),
        )

    override suspend fun updateQuote(quote: Quote) {
        quoteDao.update(quote.toEntity())
    }

    override suspend fun deleteQuote(quoteId: Long) {
        quoteDao.deleteById(quoteId)
    }

    override suspend fun seedQuotes(quotes: List<Quote>) {
        quoteDao.insertAll(quotes.toEntities())
    }

    override suspend fun replaceQuotes(quotes: List<Quote>) {
        quoteDao.replaceAll(quotes.toEntities())
    }

    override suspend fun replaceQuotesInCategory(category: String, quotes: List<Quote>) {
        quoteDao.replaceCategory(category, quotes.toInsertEntities(category))
        quoteShuffleDao.deleteByPoolCategory(category)
    }

    override suspend fun getQuoteCount(): Int = quoteDao.count()

    override suspend fun getRandomQuote(category: String?): Quote? =
        if (category.isNullOrBlank()) {
            quoteDao.getRandom()?.toDomain()
        } else {
            quoteDao.getRandomByCategory(category)?.toDomain()
        }

    override suspend fun getShuffleState(reminderId: Long): QuoteShuffleState? {
        val entity = quoteShuffleDao.getByReminderId(reminderId) ?: return null
        val ids = entity.shownQuoteIds
            .split(",")
            .mapNotNull { it.trim().toLongOrNull() }
            .toCollection(LinkedHashSet())
        return QuoteShuffleState(
            reminderId = entity.reminderId,
            poolCategory = entity.poolCategory,
            shownQuoteIds = ids,
            updatedAt = entity.updatedAt,
        )
    }

    override suspend fun saveShuffleState(state: QuoteShuffleState) {
        quoteShuffleDao.upsert(
            QuoteShuffleStateEntity(
                reminderId = state.reminderId,
                poolCategory = state.poolCategory,
                shownQuoteIds = state.shownQuoteIds.joinToString(","),
                updatedAt = state.updatedAt,
            ),
        )
    }

    override suspend fun clearShuffleStateForPool(poolCategory: String) {
        quoteShuffleDao.deleteByPoolCategory(poolCategory)
    }

    private fun List<Quote>.toEntities(): List<QuoteEntity> = map { quote ->
        QuoteEntity(
            text = quote.text,
            author = quote.author,
            category = quote.category,
        )
    }

    private fun List<Quote>.toInsertEntities(category: String): List<QuoteEntity> = map { quote ->
        QuoteEntity(
            text = quote.text,
            author = quote.author,
            category = category,
        )
    }
}
