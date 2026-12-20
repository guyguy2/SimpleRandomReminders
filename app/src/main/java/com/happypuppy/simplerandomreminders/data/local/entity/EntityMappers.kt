package com.happypuppy.simplerandomreminders.data.local.entity

import com.happypuppy.simplerandomreminders.domain.model.ActionItem
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import java.time.DayOfWeek

fun ReminderEntity.toDomain(actionItems: List<ActionItem> = emptyList()) = Reminder(
    id = id,
    message = message,
    color = ReminderColor.fromHex(colorHex),
    isActive = isActive,
    frequencyPerDay = frequencyPerDay,
    timeWindowStartMinutes = timeWindowStartMinutes,
    timeWindowEndMinutes = timeWindowEndMinutes,
    activeDays = activeDays.split(",")
        .filter { it.isNotBlank() }
        .map { DayOfWeek.of(it.trim().toInt()) }
        .toSet(),
    notificationSoundUri = notificationSoundUri,
    actionItems = actionItems,
    quoteCategory = quoteCategory,
    iconEmoji = iconEmoji,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun Reminder.toEntity() = ReminderEntity(
    id = id,
    message = message,
    colorHex = color.hex,
    isActive = isActive,
    frequencyPerDay = frequencyPerDay,
    timeWindowStartMinutes = timeWindowStartMinutes,
    timeWindowEndMinutes = timeWindowEndMinutes,
    activeDays = activeDays.map { it.value }.sorted().joinToString(","),
    notificationSoundUri = notificationSoundUri,
    quoteCategory = quoteCategory,
    iconEmoji = iconEmoji,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun ReminderWithActions.toDomain(): Reminder =
    reminder.toDomain(actionItems.map { it.toDomain() })

fun ActionItemEntity.toDomain() = ActionItem(
    id = id,
    reminderId = reminderId,
    question = question,
    isCompleted = isCompleted,
    completedAt = completedAt,
)

fun ActionItem.toEntity() = ActionItemEntity(
    id = id,
    reminderId = reminderId,
    question = question,
    isCompleted = isCompleted,
    completedAt = completedAt,
)

fun QuoteEntity.toDomain() = Quote(
    id = id,
    text = text,
    author = author,
    category = category,
)

fun Quote.toEntity() = QuoteEntity(
    id = id,
    text = text,
    author = author,
    category = category,
)

fun QuotePoolEntity.toDomain() = QuotePool(
    id = id,
    name = name,
    description = description,
    emoji = emoji,
    isBuiltIn = isBuiltIn,
    createdAt = createdAt,
    updatedAt = updatedAt,
)

fun QuotePool.toEntity() = QuotePoolEntity(
    id = id,
    name = name,
    description = description,
    emoji = emoji,
    isBuiltIn = isBuiltIn,
    createdAt = createdAt,
    updatedAt = updatedAt,
)
