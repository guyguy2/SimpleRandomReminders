package com.happypuppy.simplerandomreminders.domain.model

data class ActionItem(
    val id: Long = 0,
    val reminderId: Long = 0,
    val question: String = "",
    val isCompleted: Boolean = false,
    val completedAt: Long? = null,
)
