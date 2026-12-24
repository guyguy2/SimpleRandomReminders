package com.happypuppy.simplerandomreminders.ui.navigation

import kotlinx.serialization.Serializable

sealed interface YappRoute {
    @Serializable data object Home : YappRoute
    @Serializable data class Editor(
        val reminderId: Long = -1,
        val initialMessage: String = "",
        val presetId: String = "",
        val initialQuoteCategory: String = "",
        val initialEmoji: String = "",
    ) : YappRoute
    @Serializable data object Settings : YappRoute
    @Serializable data object About : YappRoute
    @Serializable data object Quotes : YappRoute
}
