package com.happypuppy.simplerandomreminders.util

import java.util.Locale

/** Formats minutes-since-midnight (0..1439) as 12-hour clock time (e.g. "9:00 AM"). */
fun formatMinutes(totalMinutes: Int, locale: Locale = Locale.US): String {
    val clamped = totalMinutes.coerceIn(0, 23 * 60 + 59)
    val hours = clamped / 60
    val minutes = clamped % 60
    val period = if (hours < 12) "AM" else "PM"
    val displayHour = when {
        hours == 0 -> 12
        hours > 12 -> hours - 12
        else -> hours
    }
    return String.format(locale, "%d:%02d %s", displayHour, minutes, period)
}
