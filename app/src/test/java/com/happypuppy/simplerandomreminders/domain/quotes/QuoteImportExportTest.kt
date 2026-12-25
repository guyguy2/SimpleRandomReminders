package com.happypuppy.simplerandomreminders.domain.quotes

import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class QuoteImportExportTest {

    @Test
    fun `parseBulkText handles bullets smart quotes author separators and deduplicates`() {
        val raw = """
            - "Stay hungry, stay foolish." — Steve Jobs
            * Progress, not perfection - Anonymous
            1. Breathe deeply -- Seneca
            “Look inward.” ~ Marcus Aurelius
            • Just keep moving
            just keep moving
            
        """.trimIndent()

        val parsed = QuoteImportExport.parseBulkText(raw, category = "custom_test")

        assertEquals(5, parsed.size)
        assertEquals("Stay hungry, stay foolish.", parsed[0].text)
        assertEquals("Steve Jobs", parsed[0].author)
        assertEquals("Progress, not perfection", parsed[1].text)
        assertEquals("Anonymous", parsed[1].author)
        assertEquals("Breathe deeply", parsed[2].text)
        assertEquals("Seneca", parsed[2].author)
        assertEquals("Look inward.", parsed[3].text)
        assertEquals("Marcus Aurelius", parsed[3].author)
        assertEquals("Just keep moving", parsed[4].text)
        assertEquals("", parsed[4].author)
        assertTrue(parsed.all { it.category == "custom_test" })
    }

    @Test
    fun `export and import pool as JSON round trips metadata and quotes`() {
        val pool = QuotePool(
            id = "custom_morning",
            name = "Morning Fuel",
            description = "Quick resets before standup",
            emoji = "\u2600\uFE0F",
            isBuiltIn = false,
        )
        val quotes = listOf(
            Quote(id = 1, text = "Begin gently.", author = "Maya", category = pool.id),
            Quote(id = 2, text = "One thing at a time.", author = "", category = pool.id),
        )

        val encoded = QuoteImportExport.exportPoolAsJson(pool, quotes)
        val decoded = QuoteImportExport.parseImportedPool(encoded, fallbackName = "Fallback")

        assertEquals("Morning Fuel", decoded.name)
        assertEquals("Quick resets before standup", decoded.description)
        assertEquals("\u2600\uFE0F", decoded.emoji)
        assertEquals(2, decoded.quotes.size)
        assertEquals("Begin gently.", decoded.quotes[0].text)
        assertEquals("Maya", decoded.quotes[0].author)
        assertEquals("One thing at a time.", decoded.quotes[1].text)
        assertEquals("", decoded.quotes[1].author)
    }

    @Test
    fun `export and import pool as text preserves headers and authors`() {
        val pool = QuotePool(
            id = "custom_calm",
            name = "Evening Calm",
            description = "Wind down lines",
            emoji = "\uD83C\uDF19",
            isBuiltIn = false,
        )
        val quotes = listOf(
            Quote(id = 1, text = "Let go of today.", author = "Seneca", category = pool.id),
            Quote(id = 2, text = "Rest is productive.", author = "Unknown", category = pool.id),
        )

        val text = QuoteImportExport.exportPoolAsText(pool, quotes)
        val decoded = QuoteImportExport.parseImportedPool(text, fallbackName = "Fallback")

        assertEquals("Evening Calm", decoded.name)
        assertEquals("Wind down lines", decoded.description)
        assertEquals(2, decoded.quotes.size)
        assertEquals("Seneca", decoded.quotes[0].author)
        assertEquals("", decoded.quotes[1].author)
    }

    @Test(expected = IllegalArgumentException::class)
    fun `parseImportedPool rejects empty content`() {
        QuoteImportExport.parseImportedPool("   \n  ", fallbackName = "Empty")
    }

    @Test
    fun `export and import single-pool CSV handles BOM commas escaped quotes and CRLF`() {
        val quotes = listOf(
            Quote(id = 1, text = "Be yourself, everyone else is taken.", author = "Oscar Wilde", category = "c"),
            Quote(id = 2, text = "He said \"keep going\".", author = "", category = "c"),
        )

        val csv = "\uFEFF" + QuoteImportExport.exportPoolAsCsv(quotes)
        val imported = QuoteImportExport.parseImportedPools(csv, fallbackName = "Favorites", fileExtension = "csv")

        assertEquals(1, imported.size)
        assertEquals("Favorites", imported.single().name)
        assertEquals(2, imported.single().quotes.size)
        assertEquals("Be yourself, everyone else is taken.", imported.single().quotes[0].text)
        assertEquals("Oscar Wilde", imported.single().quotes[0].author)
        assertEquals("He said \"keep going\".", imported.single().quotes[1].text)
        assertEquals("", imported.single().quotes[1].author)
    }

    @Test
    fun `parseImportedPools splits multi-pool CSV when pool or category column is present`() {
        val csv = """
            text,author,category
            "Breathe, slowly.",Thich Nhat Hanh,Mindfulness
            "Focus on one task",,Work
            "Smile at the sky",Maya,Mindfulness
        """.trimIndent()

        val imported = QuoteImportExport.parseImportedPools(csv, fallbackName = "Sheet", fileExtension = "csv")

        assertEquals(2, imported.size)
        assertEquals("Mindfulness", imported[0].name)
        assertEquals(2, imported[0].quotes.size)
        assertEquals("Work", imported[1].name)
        assertEquals(1, imported[1].quotes.size)
    }

    @Test
    fun `parseImportedPools auto-detects headered CSV without file extension`() {
        val csv = "quote,author\n\"Act, don't react.\",Seneca\n"

        val imported = QuoteImportExport.parseImportedPools(csv, fallbackName = "Auto")

        assertEquals(1, imported.size)
        assertEquals("Act, don't react.", imported.single().quotes.single().text)
        assertEquals("Seneca", imported.single().quotes.single().author)
    }

    @Test
    fun `sampleCsvTemplate parses cleanly into example pools`() {
        val sample = QuoteImportExport.sampleCsvTemplate()
        val imported = QuoteImportExport.parseImportedPools(sample, fallbackName = "Sample", fileExtension = "csv")

        assertEquals(2, imported.size)
        assertEquals("Daily Focus", imported[0].name)
        assertEquals(2, imported[0].quotes.size)
        assertTrue(imported[0].hasExplicitPoolColumn)
        assertEquals("Stoic Notes", imported[1].name)
        assertEquals(1, imported[1].quotes.size)
        assertTrue(imported[1].hasExplicitPoolColumn)
    }

    @Test
    fun `hasExplicitPoolColumn is false without pool column or when pool cells are blank`() {
        val noPoolCol = QuoteImportExport.parseImportedPools(
            "text,author\nKeep going,Ada\n",
            fallbackName = "Sheet",
            fileExtension = "csv",
        ).single()
        val blankPoolCol = QuoteImportExport.parseImportedPools(
            "text,author,pool\nKeep going,Ada,\n",
            fallbackName = "Sheet",
            fileExtension = "csv",
        ).single()

        assertEquals(false, noPoolCol.hasExplicitPoolColumn)
        assertEquals(false, blankPoolCol.hasExplicitPoolColumn)
    }

    @Test
    fun `parseImportedPools rejects content exceeding MAX_IMPORT_CHARS`() {
        val oversized = "a".repeat(QuoteImportExport.MAX_IMPORT_CHARS + 1)

        assertThrows(IllegalArgumentException::class.java) {
            QuoteImportExport.parseImportedPools(oversized, fallbackName = "Huge")
        }
    }

    @Test
    fun `parseBulkText rejects input exceeding MAX_IMPORT_CHARS`() {
        val oversized = "a".repeat(QuoteImportExport.MAX_IMPORT_CHARS + 1)

        assertThrows(IllegalArgumentException::class.java) {
            QuoteImportExport.parseBulkText(oversized, category = "custom_test")
        }
    }

    @Test
    fun `parseImportedPools rejects CSV exceeding MAX_IMPORT_POOLS`() {
        val csv = buildString {
            append("text,author,pool\n")
            for (i in 1..(QuoteImportExport.MAX_IMPORT_POOLS + 1)) {
                append("q$i,,Pool$i\n")
            }
        }

        assertThrows(IllegalArgumentException::class.java) {
            QuoteImportExport.parseImportedPools(csv, fallbackName = "ManyPools", fileExtension = "csv")
        }
    }

    @Test
    fun `parseImportedPools rejects CSV exceeding MAX_IMPORT_QUOTES`() {
        val csv = buildString {
            append("text,author\n")
            for (i in 1..(QuoteImportExport.MAX_IMPORT_QUOTES + 1)) {
                append("q$i,\n")
            }
        }

        assertThrows(IllegalArgumentException::class.java) {
            QuoteImportExport.parseImportedPools(csv, fallbackName = "ManyQuotes", fileExtension = "csv")
        }
    }

    @Test
    fun `parseImportedPools rejects JSON exceeding MAX_IMPORT_QUOTES`() {
        val quotesJson = (1..(QuoteImportExport.MAX_IMPORT_QUOTES + 1)).joinToString(",") { idx ->
            """{"text":"q$idx"}"""
        }
        val json = """{"name":"Huge","quotes":[$quotesJson]}"""

        assertThrows(IllegalArgumentException::class.java) {
            QuoteImportExport.parseImportedPools(json, fallbackName = "HugeJson", fileExtension = "json")
        }
    }

    @Test
    fun `parseImportedPools rejects TXT exceeding MAX_IMPORT_QUOTES`() {
        val txt = buildString {
            for (i in 1..(QuoteImportExport.MAX_IMPORT_QUOTES + 1)) {
                append("q$i\n")
            }
        }

        assertThrows(IllegalArgumentException::class.java) {
            QuoteImportExport.parseImportedPools(txt, fallbackName = "HugeTxt", fileExtension = "txt")
        }
    }
}
