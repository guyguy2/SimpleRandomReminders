package com.happypuppy.simplerandomreminders.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.happypuppy.simplerandomreminders.data.local.entity.QuoteShuffleStateEntity

@Dao
interface QuoteShuffleDao {

    @Query("SELECT * FROM quote_shuffle_state WHERE reminderId = :reminderId LIMIT 1")
    suspend fun getByReminderId(reminderId: Long): QuoteShuffleStateEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(state: QuoteShuffleStateEntity)

    @Query("DELETE FROM quote_shuffle_state WHERE reminderId = :reminderId")
    suspend fun deleteByReminderId(reminderId: Long)

    @Query("DELETE FROM quote_shuffle_state WHERE poolCategory = :poolCategory")
    suspend fun deleteByPoolCategory(poolCategory: String)
}
