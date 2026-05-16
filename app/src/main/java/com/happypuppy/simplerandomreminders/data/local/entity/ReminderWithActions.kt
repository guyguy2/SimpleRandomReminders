package com.happypuppy.simplerandomreminders.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation

/**
 * Room relation POJO: a reminder together with all of its action items.
 *
 * Used by `@Transaction`-annotated DAO queries so Room can load the reminder rows
 * and their action items in two SQL statements total instead of N+1.
 */
data class ReminderWithActions(
    @Embedded val reminder: ReminderEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "reminderId",
    )
    val actionItems: List<ActionItemEntity>,
)
