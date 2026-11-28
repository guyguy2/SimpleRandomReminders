package com.happypuppy.simplerandomreminders.data.quotes

import android.content.Context
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.Quote
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Loads the bundled motivational-quotes JSON shipped in `res/raw/quotes`. Extracted so
 * [com.happypuppy.simplerandomreminders.ui.screen.quotes.QuotesViewModel] can be unit-tested
 * without an Android [Context] or raw resource.
 *
 * Concrete implementation: [RawResourceBundledQuotesLoader].
 */
interface BundledQuotesLoader {
    fun loadBundledQuotes(): List<Quote>
}

@Serializable
private data class QuoteJson(
    val text: String,
    val author: String,
    val category: String,
)

@Singleton
class RawResourceBundledQuotesLoader @Inject constructor(
    @param:ApplicationContext private val context: Context,
) : BundledQuotesLoader {

    override fun loadBundledQuotes(): List<Quote> {
        val jsonString = context.resources.openRawResource(R.raw.quotes)
            .bufferedReader()
            .readText()
        val quoteJsonList = Json.decodeFromString<List<QuoteJson>>(jsonString)
        return quoteJsonList.map {
            Quote(text = it.text, author = it.author, category = it.category)
        }
    }
}
