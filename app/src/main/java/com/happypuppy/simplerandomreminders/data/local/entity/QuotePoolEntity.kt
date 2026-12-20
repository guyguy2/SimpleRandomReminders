package com.happypuppy.simplerandomreminders.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "quote_pools")
data class QuotePoolEntity(
    @PrimaryKey val id: String,
    val name: String,
    val description: String = "",
    val emoji: String = "\u2728",
    val isBuiltIn: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)
