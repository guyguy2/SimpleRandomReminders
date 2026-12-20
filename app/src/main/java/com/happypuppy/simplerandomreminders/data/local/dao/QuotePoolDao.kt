package com.happypuppy.simplerandomreminders.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteEntity
import com.happypuppy.simplerandomreminders.data.local.entity.QuotePoolEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface QuotePoolDao {

    @Query("SELECT * FROM quote_pools ORDER BY isBuiltIn ASC, name COLLATE NOCASE ASC")
    fun getAllPools(): Flow<List<QuotePoolEntity>>

    @Query("SELECT * FROM quote_pools ORDER BY isBuiltIn ASC, name COLLATE NOCASE ASC")
    suspend fun getAllPoolsOnce(): List<QuotePoolEntity>

    @Query("SELECT * FROM quote_pools WHERE id = :id LIMIT 1")
    suspend fun getPoolById(id: String): QuotePoolEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pool: QuotePoolEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(pools: List<QuotePoolEntity>)

    @Query("DELETE FROM quote_pools WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM quotes WHERE category = :category")
    suspend fun deleteQuotesForPool(category: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertQuotesForPool(quotes: List<QuoteEntity>)

    @Transaction
    suspend fun installOrReplacePool(pool: QuotePoolEntity, quotes: List<QuoteEntity>) {
        upsert(pool)
        deleteQuotesForPool(pool.id)
        if (quotes.isNotEmpty()) {
            insertQuotesForPool(quotes)
        }
    }

    @Transaction
    suspend fun deletePoolWithQuotes(poolId: String) {
        deleteQuotesForPool(poolId)
        deleteById(poolId)
    }
}
