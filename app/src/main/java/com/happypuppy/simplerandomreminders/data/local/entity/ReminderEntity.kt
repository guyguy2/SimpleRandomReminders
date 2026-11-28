package com.happypuppy.simplerandomreminders.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "reminders")
data class ReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val message: String,
    val colorHex: String,
    val isActive: Boolean,
    val frequencyPerDay: Int,
    val timeWindowStartMinutes: Int,
    val timeWindowEndMinutes: Int,
    val activeDays: String, // comma-separated day numbers (1=MONDAY, 7=SUNDAY)
    val notificationSoundUri: String?,
    val quoteCategory: String? = null,
    val iconEmoji: String? = null,
    val createdAt: Long,
    val updatedAt: Long,
)
