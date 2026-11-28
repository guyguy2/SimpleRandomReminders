package com.happypuppy.simplerandomreminders.domain.model

data class Quote(
    val id: Long = 0,
    val text: String,
    val author: String,
    val category: String,
)

data class QuotePack(
    val id: String,
    val name: String,
    val description: String,
    val emoji: String,
    val quotes: List<Quote>,
)
