package com.happypuppy.simplerandomreminders.domain.model

data class Quote(
    val id: Long = 0,
    val text: String,
    val author: String,
    val category: String,
)
