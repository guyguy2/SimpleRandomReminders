package com.happypuppy.simplerandomreminders.domain.model

import androidx.compose.ui.graphics.Color
import com.happypuppy.simplerandomreminders.ui.theme.ReminderBlue
import com.happypuppy.simplerandomreminders.ui.theme.ReminderGreen
import com.happypuppy.simplerandomreminders.ui.theme.ReminderIndigo
import com.happypuppy.simplerandomreminders.ui.theme.ReminderOrange
import com.happypuppy.simplerandomreminders.ui.theme.ReminderPink
import com.happypuppy.simplerandomreminders.ui.theme.ReminderPurple
import com.happypuppy.simplerandomreminders.ui.theme.ReminderTeal
import com.happypuppy.simplerandomreminders.ui.theme.ReminderYellow

enum class ReminderColor(val color: Color, val hex: String, val label: String) {
    TEAL(ReminderTeal, "#35B5B5", "Teal"),
    ORANGE(ReminderOrange, "#FF6B4A", "Orange"),
    BLUE(ReminderBlue, "#4A90D9", "Blue"),
    PURPLE(ReminderPurple, "#9B59B6", "Purple"),
    GREEN(ReminderGreen, "#2ECC71", "Green"),
    YELLOW(ReminderYellow, "#F1C40F", "Yellow"),
    PINK(ReminderPink, "#E91E63", "Pink"),
    INDIGO(ReminderIndigo, "#3F51B5", "Indigo");

    companion object {
        fun fromHex(hex: String): ReminderColor =
            entries.firstOrNull { it.hex.equals(hex, ignoreCase = true) } ?: TEAL
    }
}
