package com.happypuppy.simplerandomreminders.ui.theme

import androidx.compose.ui.graphics.Color
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor

/** Maps domain [ReminderColor] to a Compose [Color] for UI rendering. */
val ReminderColor.color: Color
    get() = when (this) {
        ReminderColor.TEAL -> ReminderTeal
        ReminderColor.ORANGE -> ReminderOrange
        ReminderColor.BLUE -> ReminderBlue
        ReminderColor.PURPLE -> ReminderPurple
        ReminderColor.GREEN -> ReminderGreen
        ReminderColor.YELLOW -> ReminderYellow
        ReminderColor.PINK -> ReminderPink
        ReminderColor.INDIGO -> ReminderIndigo
    }
