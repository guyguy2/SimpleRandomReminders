package com.happypuppy.simplerandomreminders.data.quotes

import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePack
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/**
 * Loads the bundled on-device quote packs shipped under `assets/quote_packs/`. Extracted so
 * ViewModels and [com.happypuppy.simplerandomreminders.domain.quotes.QuoteMessageResolver]
 * can be unit-tested without an Android [android.content.Context] or AssetManager.
 *
 * Concrete implementation: [AssetBundledQuotesLoader].
 */
interface BundledQuotesLoader {
    val packVersion: Int
        get() = CURRENT_PACK_VERSION

    suspend fun loadQuotePacks(): List<QuotePack>

    suspend fun loadBundledQuotes(): List<Quote> = loadQuotePacks().flatMap { it.quotes }

    companion object {
        /** Bump whenever bundled quote pack JSON files under assets/quote_packs change so existing installs refresh. */
        const val CURRENT_PACK_VERSION = 2
        const val ASSET_DIR = "quote_packs"
    }
}

@Serializable
private data class QuoteEntryJson(
    val text: String,
    val author: String,
)

@Serializable
private data class QuotePackJson(
    val id: String,
    val name: String,
    val description: String,
    val emoji: String,
    val quotes: List<QuoteEntryJson>,
)

/**
 * Pure Kotlin JSON parser for on-device quote pack files in assets/quote_packs.
 */
object QuotePackParser {
    private val json = Json {
        ignoreUnknownKeys = true
    }

    fun parse(jsonString: String): QuotePack {
        val pack = json.decodeFromString<QuotePackJson>(jsonString)
        return QuotePack(
            id = pack.id,
            name = pack.name,
            description = pack.description,
            emoji = pack.emoji,
            quotes = pack.quotes.map { entry ->
                Quote(
                    text = entry.text,
                    author = entry.author,
                    category = pack.id,
                )
            },
        )
    }

    fun sortPacks(packs: List<QuotePack>): List<QuotePack> {
        val order = QuotePoolCategory.entries
        return packs.sortedWith(
            compareBy<QuotePack>(
                { pack -> order.indexOf(pack.id).let { idx -> if (idx >= 0) idx else Int.MAX_VALUE } },
                { pack -> pack.name },
            ),
        )
    }
}
