package com.happypuppy.simplerandomreminders.domain.model

import java.time.DayOfWeek

data class Reminder(
    val id: Long = 0,
    val message: String = "",
    val color: ReminderColor = ReminderColor.TEAL,
    val isActive: Boolean = true,
    val frequencyPerDay: Int = 3,
    val timeWindowStartMinutes: Int = 540, // 09:00
    val timeWindowEndMinutes: Int = 1260, // 21:00
    val activeDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val notificationSoundUri: String? = null,
    val actionItems: List<ActionItem> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)
