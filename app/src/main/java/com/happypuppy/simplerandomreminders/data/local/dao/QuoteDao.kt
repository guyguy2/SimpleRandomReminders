package com.happypuppy.simplerandomreminders.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteEntity
import kotlinx.coroutines.flow.Flow

data class CategoryCountRow(
    val category: String,
    val quoteCount: Int,
)

@Dao
interface QuoteDao {

    @Query("SELECT * FROM quotes ORDER BY id ASC")
    fun getAll(): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes ORDER BY id ASC")
    suspend fun getAllOnce(): List<QuoteEntity>

    @Query("SELECT * FROM quotes WHERE category = :category ORDER BY id ASC")
    fun getByCategory(category: String): Flow<List<QuoteEntity>>

    @Query("SELECT * FROM quotes WHERE category = :category ORDER BY id ASC")
    suspend fun getByCategoryOnce(category: String): List<QuoteEntity>

    @Query("SELECT DISTINCT category FROM quotes ORDER BY category")
    fun getCategories(): Flow<List<String>>

    @Query("SELECT category, COUNT(*) AS quoteCount FROM quotes GROUP BY category")
    fun getQuoteCountsByCategory(): Flow<List<CategoryCountRow>>

    @Query("SELECT * FROM quotes WHERE text LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%' ORDER BY id ASC")
    fun search(query: String): Flow<List<QuoteEntity>>

    @Query(
        "SELECT * FROM quotes WHERE category = :category AND " +
            "(text LIKE '%' || :query || '%' OR author LIKE '%' || :query || '%') ORDER BY id ASC",
    )
    fun searchInCategory(category: String, query: String): Flow<List<QuoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(quote: QuoteEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(quotes: List<QuoteEntity>)

    @Update
    suspend fun update(quote: QuoteEntity)

    @Query("DELETE FROM quotes WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM quotes WHERE category = :category")
    suspend fun deleteByCategory(category: String)

    @Query("DELETE FROM quotes")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAll(quotes: List<QuoteEntity>) {
        deleteAll()
        insertAll(quotes)
    }

    @Transaction
    suspend fun replaceCategory(category: String, quotes: List<QuoteEntity>) {
        deleteByCategory(category)
        if (quotes.isNotEmpty()) {
            insertAll(quotes)
        }
    }

    @Query("SELECT COUNT(*) FROM quotes")
    suspend fun count(): Int

    @Query("SELECT COUNT(*) FROM quotes WHERE category = :category")
    suspend fun countByCategory(category: String): Int

    @Query("SELECT * FROM quotes ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandom(): QuoteEntity?

    @Query("SELECT * FROM quotes WHERE category = :category ORDER BY RANDOM() LIMIT 1")
    suspend fun getRandomByCategory(category: String): QuoteEntity?
}
