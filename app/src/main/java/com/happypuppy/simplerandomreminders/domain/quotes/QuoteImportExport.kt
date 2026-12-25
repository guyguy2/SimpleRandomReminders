package com.happypuppy.simplerandomreminders.domain.quotes

import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

enum class QuoteExportFormat(val extension: String, val mimeType: String) {
    JSON(extension = "json", mimeType = "application/json"),
    CSV(extension = "csv", mimeType = "text/csv"),
    TEXT(extension = "txt", mimeType = "text/plain"),
}

@Serializable
data class ExportedQuoteJson(
    val text: String,
    val author: String = "",
)

@Serializable
data class ExportedQuotePoolJson(
    val id: String = "",
    val name: String = "",
    val description: String = "",
    val emoji: String = "\u2728",
    val quotes: List<ExportedQuoteJson> = emptyList(),
)

data class ParsedQuotePoolImport(
    val name: String,
    val description: String,
    val emoji: String,
    val quotes: List<Quote>,
    val hasExplicitPoolColumn: Boolean = false,
)

/**
 * Pure Kotlin parser/serializer for bulk-pasting quotes and exchanging quote pools as JSON, CSV
 * (RFC 4180, single-pool or multi-pool via pool/category column), or plain TXT.
 */
object QuoteImportExport {
    const val MAX_IMPORT_CHARS = 5 * 1024 * 1024
    const val MAX_IMPORT_POOLS = 200
    const val MAX_IMPORT_QUOTES = 10_000

    private const val MAX_AUTHOR_LENGTH = 60
    private val BULLET_PREFIX_REGEX = Regex("""^(?:[-*\u2022]|\d+[.)])\s+""")
    private val AUTHOR_SEPARATOR_REGEX = Regex("""\s+(?:\u2014|--|-|~)\s+""")
    private val TEXT_HEADERS = setOf("text", "quote", "message", "body", "content")
    private val AUTHOR_HEADERS = setOf("author", "by", "attribution", "source")
    private val POOL_HEADERS = setOf("pool", "category", "pack", "group", "collection", "list")
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    /**
     * Parses multi-line user input into deduplicated quotes.
     * Supports optional bullets (`-`, `*`, `1.`), surrounding straight/curly quotes,
     * and optional trailing author separated by ` - `, ` -- `, ` — `, or ` ~ `.
     */
    fun parseBulkText(rawText: String, category: String): List<Quote> {
        if (rawText.length > MAX_IMPORT_CHARS) {
            throw IllegalArgumentException("Import exceeds maximum size of $MAX_IMPORT_CHARS characters")
        }
        val seen = mutableSetOf<String>()
        val result = mutableListOf<Quote>()

        rawText.lineSequence().forEach { rawLine ->
            val cleaned = rawLine.trim().replace(BULLET_PREFIX_REGEX, "").trim()
            if (cleaned.isEmpty()) return@forEach

            val (textPart, authorPart) = splitTextAndAuthor(cleaned)
            val normalizedText = stripWrappingQuotes(textPart).trim()
            if (normalizedText.isEmpty()) return@forEach

            val normalizedAuthor = authorPart.trim()
            val dedupeKey = "${normalizedText.lowercase()}|${normalizedAuthor.lowercase()}"
            if (seen.add(dedupeKey)) {
                if (result.size >= MAX_IMPORT_QUOTES) {
                    throw IllegalArgumentException("Import exceeds maximum of $MAX_IMPORT_QUOTES quotes")
                }
                result += Quote(
                    text = normalizedText,
                    author = normalizedAuthor,
                    category = category,
                )
            }
        }
        return result
    }

    fun exportPoolAsJson(pool: QuotePool, quotes: List<Quote>): String {
        val payload = ExportedQuotePoolJson(
            id = pool.id,
            name = pool.name,
            description = pool.description,
            emoji = pool.emoji,
            quotes = quotes.map { ExportedQuoteJson(text = it.text, author = it.author) },
        )
        return json.encodeToString(ExportedQuotePoolJson.serializer(), payload)
    }

    /**
     * Sample RFC 4180 CSV template demonstrating the optional `pool` column for multi-pool imports.
     */
    fun sampleCsvTemplate(): String =
        "text,author,pool\r\n" +
            "\"Start where you are. Use what you have. Do what you can.\",Arthur Ashe,Daily Focus\r\n" +
            "\"Progress, not perfection.\",,Daily Focus\r\n" +
            "\"We suffer more often in imagination than in reality.\",Seneca,Stoic Notes\r\n"

    /**
     * Exports quotes as RFC 4180 CSV with a `text,author` header row.
     */
    fun exportPoolAsCsv(quotes: List<Quote>): String = buildString {
        append("text,author\r\n")
        quotes.forEach { quote ->
            val author = quote.author.trim().takeUnless { it.equals("Unknown", ignoreCase = true) }.orEmpty()
            append(escapeCsvField(quote.text))
            append(',')
            append(escapeCsvField(author))
            append("\r\n")
        }
    }

    fun exportPoolAsText(pool: QuotePool, quotes: List<Quote>): String = buildString {
        if (pool.name.isNotBlank()) {
            appendLine("# ${pool.name}")
        }
        if (pool.description.isNotBlank()) {
            appendLine("# ${pool.description}")
        }
        if (pool.name.isNotBlank() || pool.description.isNotBlank()) {
            appendLine()
        }
        quotes.forEach { quote ->
            val author = quote.author.trim()
            if (author.isNotBlank() && !author.equals("Unknown", ignoreCase = true)) {
                appendLine("${quote.text} \u2014 $author")
            } else {
                appendLine(quote.text)
            }
        }
    }.trimEnd()

    /**
     * Parses JSON, RFC 4180 CSV (single-pool or multi-pool when a pool/category header column is
     * present), or plain text into one or more [ParsedQuotePoolImport] records.
     */
    fun parseImportedPools(
        rawContent: String,
        fallbackName: String,
        fileExtension: String = "",
        category: String = "",
    ): List<ParsedQuotePoolImport> {
        if (rawContent.length > MAX_IMPORT_CHARS) {
            throw IllegalArgumentException("Import exceeds maximum size of $MAX_IMPORT_CHARS characters")
        }
        val withoutBom = rawContent.removePrefix("\uFEFF")
        val trimmed = withoutBom.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("File is empty")
        }

        val pools = when {
            trimmed.startsWith("{") -> listOf(parseJsonPool(trimmed, fallbackName, category))
            looksLikeCsv(trimmed, fileExtension) -> parseCsvPools(withoutBom, fallbackName, category)
            else -> listOf(parseTextPool(trimmed, fallbackName, category))
        }
        if (pools.size > MAX_IMPORT_POOLS) {
            throw IllegalArgumentException("Import exceeds maximum of $MAX_IMPORT_POOLS pools")
        }
        if (pools.sumOf { it.quotes.size } > MAX_IMPORT_QUOTES) {
            throw IllegalArgumentException("Import exceeds maximum of $MAX_IMPORT_QUOTES quotes")
        }
        return pools
    }

    /**
     * Convenience wrapper for single-pool imports.
     */
    fun parseImportedPool(
        rawContent: String,
        fallbackName: String,
        fileExtension: String = "",
        category: String = "",
    ): ParsedQuotePoolImport = parseImportedPools(rawContent, fallbackName, fileExtension, category).first()

    /**
     * RFC 4180 CSV parser supporting UTF-8 BOM stripping, quoted fields with commas/newlines,
     * doubled `""` escapes, and CRLF/LF/CR line endings.
     */
    internal fun parseCsvRows(rawCsv: String): List<List<String>> {
        val input = rawCsv.removePrefix("\uFEFF")
        val rows = mutableListOf<List<String>>()
        var currentRow = mutableListOf<String>()
        val field = StringBuilder()
        var inQuotes = false
        var i = 0

        fun finishRow() {
            currentRow += field.toString()
            field.setLength(0)
            if (currentRow.any { it.isNotBlank() }) {
                rows += currentRow
            }
            currentRow = mutableListOf()
        }

        while (i < input.length) {
            val ch = input[i]
            when {
                inQuotes -> {
                    if (ch == '"') {
                        if (i + 1 < input.length && input[i + 1] == '"') {
                            field.append('"')
                            i++
                        } else {
                            inQuotes = false
                        }
                    } else {
                        field.append(ch)
                    }
                }
                ch == '"' && field.isEmpty() -> inQuotes = true
                ch == ',' -> {
                    currentRow += field.toString()
                    field.setLength(0)
                }
                ch == '\r' -> {
                    finishRow()
                    if (i + 1 < input.length && input[i + 1] == '\n') {
                        i++
                    }
                }
                ch == '\n' -> finishRow()
                else -> field.append(ch)
            }
            i++
        }

        if (field.isNotEmpty() || currentRow.isNotEmpty()) {
            finishRow()
        }
        return rows
    }

    private fun looksLikeCsv(trimmed: String, fileExtension: String): Boolean {
        if (fileExtension.equals("csv", ignoreCase = true)) return true
        val firstLine = trimmed.lineSequence().firstOrNull { it.isNotBlank() }?.trim().orEmpty()
        if (firstLine.isEmpty()) return false
        if (firstLine.startsWith("#")) return false
        if (firstLine.startsWith("\"") && firstLine.contains("\",")) return true
        val headerCols = parseCsvRows(firstLine).firstOrNull()?.map { it.trim().lowercase() }.orEmpty()
        if (headerCols.size >= 2) {
            val hasTextHeader = headerCols.any { it in TEXT_HEADERS }
            val hasOtherKnown = headerCols.any { it in AUTHOR_HEADERS || it in POOL_HEADERS }
            if (hasTextHeader && hasOtherKnown) return true
        }
        return headerCols.size == 1 && headerCols.first() in TEXT_HEADERS
    }

    private fun parseCsvPools(
        rawCsv: String,
        fallbackName: String,
        category: String,
    ): List<ParsedQuotePoolImport> {
        val rows = parseCsvRows(rawCsv)
        if (rows.isEmpty()) {
            throw IllegalArgumentException("No valid quotes found in CSV")
        }

        val firstRowLower = rows.first().map { it.trim().lowercase() }
        val textHeaderIdx = firstRowLower.indexOfFirst { it in TEXT_HEADERS }
        val authorHeaderIdx = firstRowLower.indexOfFirst { it in AUTHOR_HEADERS }
        val poolHeaderIdx = firstRowLower.indexOfFirst { it in POOL_HEADERS }
        val hasHeader = textHeaderIdx >= 0

        val dataRows = if (hasHeader) rows.drop(1) else rows
        val textCol = if (hasHeader) textHeaderIdx else 0
        val authorCol = when {
            hasHeader -> authorHeaderIdx
            else -> 1
        }
        val poolCol = if (hasHeader) poolHeaderIdx else -1

        val defaultPoolName = fallbackName.trim().ifBlank { "Imported Pool" }
        val grouped = LinkedHashMap<String, MutableList<Quote>>()
        val seenByPool = mutableMapOf<String, MutableSet<String>>()
        val poolsWithExplicitName = mutableSetOf<String>()

        var totalQuotes = 0
        dataRows.forEach { row ->
            val text = row.getOrNull(textCol)?.trim().orEmpty()
            if (text.isEmpty()) return@forEach
            val author = if (authorCol >= 0) row.getOrNull(authorCol)?.trim().orEmpty() else ""
            val rawPoolCell = if (poolCol >= 0) row.getOrNull(poolCol)?.trim().orEmpty() else ""
            val poolName = rawPoolCell.ifBlank { defaultPoolName }
            if (rawPoolCell.isNotEmpty()) {
                poolsWithExplicitName += poolName
            }
            val key = "${text.lowercase()}|${author.lowercase()}"
            val seen = seenByPool.getOrPut(poolName) { mutableSetOf() }
            if (seen.add(key)) {
                val poolList = grouped[poolName] ?: run {
                    if (grouped.size >= MAX_IMPORT_POOLS) {
                        throw IllegalArgumentException("Import exceeds maximum of $MAX_IMPORT_POOLS pools")
                    }
                    mutableListOf<Quote>().also { grouped[poolName] = it }
                }
                totalQuotes++
                if (totalQuotes > MAX_IMPORT_QUOTES) {
                    throw IllegalArgumentException("Import exceeds maximum of $MAX_IMPORT_QUOTES quotes")
                }
                poolList += Quote(
                    text = text,
                    author = author,
                    category = category,
                )
            }
        }

        if (grouped.isEmpty()) {
            throw IllegalArgumentException("No valid quotes found in CSV")
        }

        return grouped.map { (name, quotes) ->
            ParsedQuotePoolImport(
                name = name,
                description = "",
                emoji = "\u2728",
                quotes = quotes,
                hasExplicitPoolColumn = name in poolsWithExplicitName,
            )
        }
    }

    private fun parseJsonPool(
        trimmed: String,
        fallbackName: String,
        category: String,
    ): ParsedQuotePoolImport {
        val parsed = json.decodeFromString(ExportedQuotePoolJson.serializer(), trimmed)
        if (parsed.quotes.size > MAX_IMPORT_QUOTES) {
            throw IllegalArgumentException("Import exceeds maximum of $MAX_IMPORT_QUOTES quotes")
        }
        val quotes = parsed.quotes
            .mapNotNull { entry ->
                val text = entry.text.trim()
                if (text.isEmpty()) null
                else Quote(text = text, author = entry.author.trim(), category = category)
            }
            .distinctBy { "${it.text.lowercase()}|${it.author.lowercase()}" }
        if (quotes.isEmpty()) {
            throw IllegalArgumentException("No valid quotes found in JSON")
        }
        return ParsedQuotePoolImport(
            name = parsed.name.trim().ifBlank { fallbackName.ifBlank { "Imported Pool" } },
            description = parsed.description.trim(),
            emoji = parsed.emoji.trim().ifBlank { "\u2728" },
            quotes = quotes,
        )
    }

    private fun parseTextPool(
        trimmed: String,
        fallbackName: String,
        category: String,
    ): ParsedQuotePoolImport {
        var inferredName = fallbackName.trim().ifBlank { "Imported Pool" }
        var inferredDescription = ""
        val bodyLines = mutableListOf<String>()
        var headerIndex = 0
        trimmed.lineSequence().forEach { line ->
            val lineTrimmed = line.trim()
            if (lineTrimmed.startsWith("#")) {
                val comment = lineTrimmed.removePrefix("#").trim()
                if (comment.isNotEmpty()) {
                    when (headerIndex) {
                        0 -> inferredName = comment
                        1 -> inferredDescription = comment
                    }
                    headerIndex++
                }
            } else {
                bodyLines += line
            }
        }

        val quotes = parseBulkText(bodyLines.joinToString("\n"), category)
        if (quotes.isEmpty()) {
            throw IllegalArgumentException("No valid quotes found in text")
        }
        return ParsedQuotePoolImport(
            name = inferredName,
            description = inferredDescription,
            emoji = "\u2728",
            quotes = quotes,
        )
    }

    private fun escapeCsvField(value: String): String {
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\n' || it == '\r' }
        return if (needsQuoting) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
    }

    private fun splitTextAndAuthor(line: String): Pair<String, String> {
        val matches = AUTHOR_SEPARATOR_REGEX.findAll(line).toList()
        val lastMatch = matches.lastOrNull() ?: return line to ""
        val textPart = line.substring(0, lastMatch.range.first).trim()
        val authorPart = line.substring(lastMatch.range.last + 1).trim()
        if (textPart.isEmpty() || authorPart.isEmpty() || authorPart.length > MAX_AUTHOR_LENGTH) {
            return line to ""
        }
        // Avoid splitting mid-sentence dashes when text is tiny and author looks like a full sentence.
        if (authorPart.endsWith(".") && authorPart.split(Regex("\\s+")).size > 5) {
            return line to ""
        }
        return textPart to authorPart
    }

    private fun stripWrappingQuotes(text: String): String {
        if (text.length < 2) return text
        val first = text.first()
        val last = text.last()
        return if ((first == '"' && last == '"') || (first == '\u201C' && last == '\u201D')) {
            text.substring(1, text.length - 1)
        } else {
            text
        }
    }
}
