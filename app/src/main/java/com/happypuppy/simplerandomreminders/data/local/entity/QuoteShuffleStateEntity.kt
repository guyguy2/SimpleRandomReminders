package com.happypuppy.simplerandomreminders.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "quote_shuffle_state",
    foreignKeys = [
        ForeignKey(
            entity = ReminderEntity::class,
            parentColumns = ["id"],
            childColumns = ["reminderId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class QuoteShuffleStateEntity(
    @PrimaryKey val reminderId: Long,
    val poolCategory: String,
    val shownQuoteIds: String,
    val updatedAt: Long,
)
