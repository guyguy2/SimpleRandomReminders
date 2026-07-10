package com.happypuppy.simplerandomreminders.domain.model

/** Reminder color identity (hex + label only). Compose Color mapping lives in the UI layer. */
enum class ReminderColor(val hex: String, val label: String) {
    TEAL("#35B5B5", "Teal"),
    ORANGE("#FF6B4A", "Orange"),
    BLUE("#4A90D9", "Blue"),
    PURPLE("#9B59B6", "Purple"),
    GREEN("#2ECC71", "Green"),
    YELLOW("#F1C40F", "Yellow"),
    PINK("#E91E63", "Pink"),
    INDIGO("#3F51B5", "Indigo");

    companion object {
        fun fromHex(hex: String): ReminderColor =
            entries.firstOrNull { it.hex.equals(hex, ignoreCase = true) } ?: TEAL
    }
}
