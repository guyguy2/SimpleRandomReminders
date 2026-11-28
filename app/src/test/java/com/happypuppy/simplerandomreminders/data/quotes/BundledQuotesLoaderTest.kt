package com.happypuppy.simplerandomreminders.data.quotes

import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.util.isSingleGrapheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File

class BundledQuotesLoaderTest {

    @Test
    fun `all 7 bundled JSON quote packs parse cleanly with 145 curated quotes`() {
        val packsDir = File("src/main/assets/${BundledQuotesLoader.ASSET_DIR}")
        assertTrue("Expected assets/quote_packs directory at ${packsDir.absolutePath}", packsDir.isDirectory)

        val jsonFiles = packsDir.listFiles { file -> file.isFile && file.extension == "json" }
            ?.sortedBy { it.name }
            .orEmpty()
        assertEquals(7, jsonFiles.size)

        val packs = QuotePackParser.sortPacks(
            jsonFiles.map { file -> QuotePackParser.parse(file.readText()) },
        )

        assertEquals(7, packs.size)
        assertEquals(7, packs.map { it.id }.toSet().size)
        assertEquals(
            listOf(
                QuotePoolCategory.MOTIVATION,
                QuotePoolCategory.POSITIVITY,
                QuotePoolCategory.MINDFULNESS,
                QuotePoolCategory.HEALTH,
                QuotePoolCategory.GRATITUDE,
                QuotePoolCategory.STOIC,
                QuotePoolCategory.HABITS,
            ),
            packs.map { it.id },
        )

        val totalQuotes = packs.sumOf { it.quotes.size }
        assertEquals(145, totalQuotes)

        packs.forEach { pack ->
            assertTrue("${pack.id} blank name", pack.name.isNotBlank())
            assertTrue("${pack.id} blank description", pack.description.isNotBlank())
            assertTrue("${pack.id} invalid emoji '${pack.emoji}'", pack.emoji.isNotBlank() && isSingleGrapheme(pack.emoji))
            assertTrue("${pack.id} should have quotes", pack.quotes.isNotEmpty())
            pack.quotes.forEach { quote ->
                assertTrue("${pack.id} blank quote text", quote.text.isNotBlank())
                assertTrue("${pack.id} blank author", quote.author.isNotBlank())
                assertEquals(pack.id, quote.category)
            }
        }
    }
}
