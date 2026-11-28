package com.happypuppy.simplerandomreminders.ui.theme

import androidx.annotation.StringRes
import androidx.compose.ui.graphics.Color
import com.happypuppy.simplerandomreminders.R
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

/** Contrasting icon/checkmark ink color (>= 3.0:1 WCAG non-text contrast) for each swatch. */
val ReminderColor.onSwatchColor: Color
    get() = when (this) {
        ReminderColor.TEAL,
        ReminderColor.ORANGE,
        ReminderColor.BLUE,
        ReminderColor.GREEN,
        ReminderColor.YELLOW,
        -> SwatchInkDark
        ReminderColor.PURPLE,
        ReminderColor.PINK,
        ReminderColor.INDIGO,
        -> SwatchInkLight
    }

/** Localized color name resource for TalkBack and labels. */
@get:StringRes
val ReminderColor.labelRes: Int
    get() = when (this) {
        ReminderColor.TEAL -> R.string.color_teal
        ReminderColor.ORANGE -> R.string.color_orange
        ReminderColor.BLUE -> R.string.color_blue
        ReminderColor.PURPLE -> R.string.color_purple
        ReminderColor.GREEN -> R.string.color_green
        ReminderColor.YELLOW -> R.string.color_yellow
        ReminderColor.PINK -> R.string.color_pink
        ReminderColor.INDIGO -> R.string.color_indigo
    }
