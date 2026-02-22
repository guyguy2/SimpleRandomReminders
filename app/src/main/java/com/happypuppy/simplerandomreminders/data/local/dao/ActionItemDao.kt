package com.happypuppy.simplerandomreminders.data.local.dao

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.happypuppy.simplerandomreminders.data.local.entity.ActionItemEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ActionItemDao {

    @Query("SELECT * FROM action_items WHERE reminderId = :reminderId")
    fun getByReminderId(reminderId: Long): Flow<List<ActionItemEntity>>

    @Query("SELECT * FROM action_items WHERE reminderId = :reminderId")
    suspend fun getByReminderIdOnce(reminderId: Long): List<ActionItemEntity>

    @Query("SELECT * FROM action_items WHERE id = :id")
    suspend fun getById(id: Long): ActionItemEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(actionItem: ActionItemEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAll(actionItems: List<ActionItemEntity>)

    @Update
    suspend fun update(actionItem: ActionItemEntity)

    @Query("DELETE FROM action_items WHERE reminderId = :reminderId")
    suspend fun deleteByReminderId(reminderId: Long)

    @Query("UPDATE action_items SET isCompleted = :isCompleted, completedAt = :completedAt WHERE id = :id")
    suspend fun setCompleted(id: Long, isCompleted: Boolean, completedAt: Long?)
}
