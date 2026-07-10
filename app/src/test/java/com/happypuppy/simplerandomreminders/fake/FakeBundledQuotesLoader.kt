package com.happypuppy.simplerandomreminders.fake

import com.happypuppy.simplerandomreminders.data.quotes.BundledQuotesLoader
import com.happypuppy.simplerandomreminders.domain.model.Quote

/**
 * Fixed-list fake of [BundledQuotesLoader]. Counts [loadBundledQuotes] calls so seed-once
 * behaviour can be asserted without reading `res/raw/quotes`.
 */
class FakeBundledQuotesLoader(
    private val quotes: List<Quote> = emptyList(),
) : BundledQuotesLoader {

    var loadCount: Int = 0
        private set

    override fun loadBundledQuotes(): List<Quote> {
        loadCount++
        return quotes
    }
}
