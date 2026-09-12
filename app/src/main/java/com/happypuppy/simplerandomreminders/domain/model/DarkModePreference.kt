package com.happypuppy.simplerandomreminders.domain.model

/** User's dark-mode choice. Lives in domain so the data layer does not depend on the UI package. */
enum class DarkModePreference {
    SYSTEM, LIGHT, DARK
}
