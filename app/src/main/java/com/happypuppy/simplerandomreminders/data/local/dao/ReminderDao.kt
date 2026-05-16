package com.happypuppy.simplerandomreminders.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.happypuppy.simplerandomreminders.data.local.entity.ReminderEntity
import com.happypuppy.simplerandomreminders.data.local.entity.ReminderWithActions
import kotlinx.coroutines.flow.Flow

@Dao
interface ReminderDao {

    @Transaction
    @Query("SELECT * FROM reminders ORDER BY createdAt DESC")
    fun getAllWithActions(): Flow<List<ReminderWithActions>>

    @Transaction
    @Query("SELECT * FROM reminders WHERE isActive = 1")
    suspend fun getActiveWithActions(): List<ReminderWithActions>

    @Transaction
    @Query("SELECT * FROM reminders WHERE id = :id")
    suspend fun getByIdWithActions(id: Long): ReminderWithActions?

    @Transaction
    @Query("SELECT * FROM reminders WHERE message LIKE '%' || :query || '%'")
    fun searchWithActions(query: String): Flow<List<ReminderWithActions>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(reminder: ReminderEntity): Long

    @Update
    suspend fun update(reminder: ReminderEntity)

    @Delete
    suspend fun delete(reminder: ReminderEntity)

    @Query("DELETE FROM reminders WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("UPDATE reminders SET isActive = :isActive, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setActive(id: Long, isActive: Boolean, updatedAt: Long = System.currentTimeMillis())

    @Query("SELECT COUNT(*) FROM reminders")
    suspend fun count(): Int
}
