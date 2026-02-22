package com.happypuppy.simplerandomreminders.domain.model

enum class SortMode(val label: String) {
    DATE_NEWEST("Newest"),
    DATE_OLDEST("Oldest"),
    ALPHABETICAL("A-Z"),
    COLOR("Color"),
}
