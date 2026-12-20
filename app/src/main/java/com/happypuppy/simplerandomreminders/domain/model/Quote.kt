package com.happypuppy.simplerandomreminders.domain.model

data class Quote(
    val id: Long = 0,
    val text: String,
    val author: String,
    val category: String,
)

data class QuotePool(
    val id: String,
    val name: String,
    val description: String = "",
    val emoji: String = "\u2728",
    val isBuiltIn: Boolean = false,
    val createdAt: Long = 0L,
    val updatedAt: Long = 0L,
)

data class QuotePoolWithCount(
    val pool: QuotePool,
    val quoteCount: Int,
)

data class QuoteShuffleState(
    val reminderId: Long,
    val poolCategory: String,
    val shownQuoteIds: Set<Long>,
    val updatedAt: Long = 0L,
)

data class QuotePack(
    val id: String,
    val name: String,
    val description: String,
    val emoji: String,
    val quotes: List<Quote>,
)

object QuotePoolId {
    private const val CUSTOM_PREFIX = "custom_"

    fun createCustomId(name: String, existingIds: Set<String>): String {
        val slug = name.lowercase()
            .replace(Regex("[^a-z0-9]+"), "_")
            .trim('_')
            .take(32)
            .ifBlank { "pool" }
        val base = "$CUSTOM_PREFIX$slug"
        if (base !in existingIds && base !in QuotePoolCategory.entries) return base
        var suffix = 2
        while ("${base}_$suffix" in existingIds || "${base}_$suffix" in QuotePoolCategory.entries) {
            suffix++
        }
        return "${base}_$suffix"
    }

    fun isBuiltInCategory(category: String): Boolean =
        category != QuotePoolCategory.ALL && category in QuotePoolCategory.entries
}
