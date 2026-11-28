package com.happypuppy.simplerandomreminders.domain.model

import java.time.DayOfWeek

enum class PresetCategory {
    INSPIRATION,
    HEALTH,
    HABITS,
    MINDFULNESS,
}

data class ReminderPreset(
    val id: String,
    val title: String,
    val subtitle: String,
    val category: PresetCategory,
    val message: String,
    val color: ReminderColor,
    val frequencyPerDay: Int,
    val timeWindowStartMinutes: Int,
    val timeWindowEndMinutes: Int,
    val activeDays: Set<DayOfWeek> = DayOfWeek.entries.toSet(),
    val actionItemQuestion: String? = null,
    val quoteCategory: String? = null,
    val isStarter: Boolean = false,
) {
    val isRotatingQuote: Boolean
        get() = !quoteCategory.isNullOrBlank()

    fun toReminder(
        isActive: Boolean = true,
        nowMillis: Long = System.currentTimeMillis(),
    ): Reminder = Reminder(
        message = message,
        color = color,
        isActive = isActive,
        frequencyPerDay = frequencyPerDay,
        timeWindowStartMinutes = timeWindowStartMinutes,
        timeWindowEndMinutes = timeWindowEndMinutes,
        activeDays = activeDays,
        actionItems = actionItemQuestion?.let { listOf(ActionItem(question = it)) }.orEmpty(),
        quoteCategory = quoteCategory,
        createdAt = nowMillis,
        updatedAt = nowMillis,
    )
}

object ReminderPresets {

    private val weekdays = setOf(
        DayOfWeek.MONDAY,
        DayOfWeek.TUESDAY,
        DayOfWeek.WEDNESDAY,
        DayOfWeek.THURSDAY,
        DayOfWeek.FRIDAY,
    )

    val all: List<ReminderPreset> = listOf(
        ReminderPreset(
            id = "quote_of_the_day",
            title = "Quote of the Day",
            subtitle = "A fresh random quote from the library each notification",
            category = PresetCategory.INSPIRATION,
            message = "Quote of the Day",
            color = ReminderColor.PURPLE,
            frequencyPerDay = 1,
            timeWindowStartMinutes = 8 * 60,
            timeWindowEndMinutes = 20 * 60,
            quoteCategory = QuotePoolCategory.ALL,
            isStarter = true,
        ),
        ReminderPreset(
            id = "drink_water",
            title = "Drink Water",
            subtitle = "Stay hydrated throughout the day",
            category = PresetCategory.HEALTH,
            message = "Time for a glass of water! Take a quick hydration break.",
            color = ReminderColor.BLUE,
            frequencyPerDay = 5,
            timeWindowStartMinutes = 9 * 60,
            timeWindowEndMinutes = 20 * 60,
            actionItemQuestion = "Did I drink a full glass?",
            isStarter = true,
        ),
        ReminderPreset(
            id = "work_out",
            title = "Move & Work Out",
            subtitle = "Nudge yourself to stay active",
            category = PresetCategory.HEALTH,
            message = "Get your body moving — quick walk, push-ups, or workout check-in!",
            color = ReminderColor.ORANGE,
            frequencyPerDay = 2,
            timeWindowStartMinutes = 7 * 60,
            timeWindowEndMinutes = 20 * 60,
            actionItemQuestion = "Did I move today?",
            isStarter = true,
        ),
        ReminderPreset(
            id = "positive_message",
            title = "Positive Message",
            subtitle = "A gentle boost of encouragement",
            category = PresetCategory.INSPIRATION,
            message = "You're doing better than you think. Take a moment to appreciate your progress.",
            color = ReminderColor.YELLOW,
            frequencyPerDay = 2,
            timeWindowStartMinutes = 9 * 60,
            timeWindowEndMinutes = 21 * 60,
            isStarter = true,
        ),
        ReminderPreset(
            id = "daily_inspiration",
            title = "Motivation Boost",
            subtitle = "Rotating motivation quotes while you work",
            category = PresetCategory.INSPIRATION,
            message = "Motivation Boost",
            color = ReminderColor.INDIGO,
            frequencyPerDay = 2,
            timeWindowStartMinutes = 8 * 60 + 30,
            timeWindowEndMinutes = 18 * 60 + 30,
            quoteCategory = QuotePoolCategory.MOTIVATION,
        ),
        ReminderPreset(
            id = "posture_stretch",
            title = "Posture & Stretch",
            subtitle = "Desk habit check-in on weekdays",
            category = PresetCategory.HABITS,
            message = "Check your posture, roll your shoulders, and stretch for 30 seconds.",
            color = ReminderColor.TEAL,
            frequencyPerDay = 4,
            timeWindowStartMinutes = 9 * 60,
            timeWindowEndMinutes = 18 * 60,
            activeDays = weekdays,
            actionItemQuestion = "Did I stretch?",
        ),
        ReminderPreset(
            id = "mindful_breath",
            title = "Mindful Moment",
            subtitle = "Rotating mindfulness quotes to pause and breathe",
            category = PresetCategory.MINDFULNESS,
            message = "Mindful Moment",
            color = ReminderColor.GREEN,
            frequencyPerDay = 3,
            timeWindowStartMinutes = 9 * 60,
            timeWindowEndMinutes = 21 * 60,
            quoteCategory = QuotePoolCategory.MINDFULNESS,
        ),
        ReminderPreset(
            id = "gratitude_checkin",
            title = "Evening Gratitude",
            subtitle = "Rotating gratitude quotes in the evening",
            category = PresetCategory.MINDFULNESS,
            message = "Evening Gratitude",
            color = ReminderColor.PINK,
            frequencyPerDay = 1,
            timeWindowStartMinutes = 18 * 60,
            timeWindowEndMinutes = 21 * 60 + 30,
            quoteCategory = QuotePoolCategory.GRATITUDE,
        ),
    )

    val starters: List<ReminderPreset> = all.filter { it.isStarter }

    fun findById(id: String): ReminderPreset? = all.firstOrNull { it.id == id }
}
