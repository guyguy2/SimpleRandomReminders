package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.data.quotes.BundledQuotesLoader
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePack

/**
 * Fixed-list fake of [BundledQuotesLoader]. Supports supplying either raw [quotes] (auto-grouped
 * into synthetic [QuotePack]s by category) or explicit [packs], and tracks load calls.
 */
class FakeBundledQuotesLoader(
    quotes: List<Quote> = emptyList(),
    packs: List<QuotePack>? = null,
    override val packVersion: Int = BundledQuotesLoader.CURRENT_PACK_VERSION,
) : BundledQuotesLoader {

    private val resolvedPacks: List<QuotePack> = packs ?: quotes.groupBy { it.category }.map { (category, list) ->
        QuotePack(
            id = category,
            name = category.replaceFirstChar { it.uppercase() },
            description = "$category quotes",
            emoji = "\u2728",
            quotes = list,
        )
    }

    var loadCount: Int = 0
        private set

    override suspend fun loadQuotePacks(): List<QuotePack> {
        loadCount++
        return resolvedPacks
    }
}
