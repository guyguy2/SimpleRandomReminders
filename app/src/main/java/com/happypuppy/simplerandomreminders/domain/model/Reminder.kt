package com.happypuppy.simplerandomreminders.domain.model

import java.time.DayOfWeek

object QuotePoolCategory {
    const val ALL = "all"
    const val MOTIVATION = "motivation"
    const val POSITIVITY = "positivity"
    const val MINDFULNESS = "mindfulness"
    const val HEALTH = "health"
    const val GRATITUDE = "gratitude"
    const val STOIC = "stoic"
    const val HABITS = "habits"

    val entries: List<String> = listOf(
        ALL,
        MOTIVATION,
        POSITIVITY,
        MINDFULNESS,
        HEALTH,
        GRATITUDE,
        STOIC,
        HABITS,
    )
}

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
    val quoteCategory: String? = null,
    val iconEmoji: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val isRotatingQuote: Boolean
        get() = !quoteCategory.isNullOrBlank()
}
