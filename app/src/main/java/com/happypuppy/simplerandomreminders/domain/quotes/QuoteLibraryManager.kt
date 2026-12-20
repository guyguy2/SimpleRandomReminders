package com.happypuppy.simplerandomreminders.domain.quotes

import com.happypuppy.simplerandomreminders.data.preferences.PreferencesDataSource
import com.happypuppy.simplerandomreminders.data.quotes.BundledQuotesLoader
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.data.repository.ReminderRepository
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePack
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolId
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

data class ImportPoolResult(
    val pool: QuotePool,
    val addedCount: Int,
    val mergedIntoExisting: Boolean,
)

/**
 * Coordinates opt-in built-in quote pack installation/removal, custom pool CRUD, bulk quote entry,
 * and one-time migration from pre-opt-in installs without touching user-created pools.
 */
@Singleton
class QuoteLibraryManager @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val reminderRepository: ReminderRepository,
    private val preferencesDataStore: PreferencesDataSource,
    private val bundledQuotesLoader: BundledQuotesLoader,
) {
    private val initMutex = Mutex()

    suspend fun loadAvailableBuiltInPacks(): List<QuotePack> = bundledQuotesLoader.loadQuotePacks()

    /**
     * One-time migration + targeted pack version refresh:
     * - Existing installs (already seeded, have quotes, or have rotating reminders referencing a
     *   built-in pack) preserve/refresh their installed built-in packs so reminders keep working.
     * - Fresh installs start with 0 built-in packs installed (pure opt-in).
     * - Subsequent pack version bumps refresh ONLY currently-installed built-in packs.
     */
    suspend fun ensureInitialized() {
        initMutex.withLock {
            val prefs = preferencesDataStore.preferences.first()
            val targetVersion = bundledQuotesLoader.packVersion
            if (prefs.quotesOptInMigrated && prefs.quotesPackVersion >= targetVersion) {
                return
            }

            val bundledPacks = bundledQuotesLoader.loadQuotePacks()
            val now = System.currentTimeMillis()

            if (!prefs.quotesOptInMigrated) {
                val existingQuotes = quoteRepository.getAllQuotesOnce()
                val existingPools = quoteRepository.getAllPoolsOnce()
                val reminders = reminderRepository.getAllReminders().first()

                val existingCategories = existingQuotes.map { it.category }.toSet()
                val existingPoolIds = existingPools.map { it.id }.toSet()
                val activeReminderBuiltInRefs = reminders
                    .filter { it.isActive }
                    .mapNotNull { it.quoteCategory }
                    .filter { it.isNotBlank() }
                    .toSet()

                val isExistingUser = prefs.quotesSeeded ||
                    existingQuotes.isNotEmpty() ||
                    existingPools.isNotEmpty() ||
                    activeReminderBuiltInRefs.isNotEmpty()

                if (isExistingUser) {
                    val hasAllReminder = QuotePoolCategory.ALL in activeReminderBuiltInRefs
                    val refreshAllBuiltIn = prefs.quotesSeeded && prefs.quotesPackVersion < targetVersion
                    val packsToSync = bundledPacks.filter { pack ->
                        refreshAllBuiltIn ||
                            hasAllReminder ||
                            pack.id in existingCategories ||
                            pack.id in existingPoolIds ||
                            pack.id in activeReminderBuiltInRefs
                    }
                    packsToSync.forEach { pack ->
                        val pool = QuotePool(
                            id = pack.id,
                            name = pack.name,
                            description = pack.description,
                            emoji = pack.emoji,
                            isBuiltIn = true,
                            createdAt = now,
                            updatedAt = now,
                        )
                        quoteRepository.installOrReplacePool(
                            pool = pool,
                            quotes = pack.quotes.map { it.copy(category = pack.id) },
                        )
                    }
                }
                preferencesDataStore.setQuotesOptInMigrated(targetVersion)
                return
            }

            // Already migrated: refresh ONLY currently-installed built-in packs.
            val installedBuiltInIds = quoteRepository.getAllPoolsOnce()
                .filter { it.isBuiltIn }
                .map { it.id }
                .toSet()
            bundledPacks
                .filter { it.id in installedBuiltInIds }
                .forEach { pack ->
                    val existing = quoteRepository.getPoolById(pack.id)
                    quoteRepository.installOrReplacePool(
                        pool = QuotePool(
                            id = pack.id,
                            name = pack.name,
                            description = pack.description,
                            emoji = pack.emoji,
                            isBuiltIn = true,
                            createdAt = existing?.createdAt ?: now,
                            updatedAt = now,
                        ),
                        quotes = pack.quotes.map { it.copy(category = pack.id) },
                    )
                }
            preferencesDataStore.setQuotesOptInMigrated(targetVersion)
        }
    }

    suspend fun installBuiltInPack(packId: String): Boolean {
        val pack = bundledQuotesLoader.loadQuotePacks().firstOrNull { it.id == packId } ?: return false
        val now = System.currentTimeMillis()
        quoteRepository.installOrReplacePool(
            pool = QuotePool(
                id = pack.id,
                name = pack.name,
                description = pack.description,
                emoji = pack.emoji,
                isBuiltIn = true,
                createdAt = now,
                updatedAt = now,
            ),
            quotes = pack.quotes.map { it.copy(category = pack.id) },
        )
        return true
    }

    suspend fun installAllBuiltInPacks(): Int {
        val packs = bundledQuotesLoader.loadQuotePacks()
        val now = System.currentTimeMillis()
        packs.forEach { pack ->
            quoteRepository.installOrReplacePool(
                pool = QuotePool(
                    id = pack.id,
                    name = pack.name,
                    description = pack.description,
                    emoji = pack.emoji,
                    isBuiltIn = true,
                    createdAt = now,
                    updatedAt = now,
                ),
                quotes = pack.quotes.map { it.copy(category = pack.id) },
            )
        }
        return packs.size
    }

    suspend fun removeBuiltInPack(packId: String) {
        val pool = quoteRepository.getPoolById(packId)
        if (pool == null || pool.isBuiltIn) {
            quoteRepository.deletePoolWithQuotes(packId)
        }
    }

    suspend fun createCustomPool(
        name: String,
        emoji: String,
        description: String = "",
    ): QuotePool {
        val existingIds = quoteRepository.getAllPoolsOnce().map { it.id }.toSet()
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Pool name cannot be empty" }
        val now = System.currentTimeMillis()
        val pool = QuotePool(
            id = QuotePoolId.createCustomId(cleanName, existingIds),
            name = cleanName,
            description = description.trim(),
            emoji = emoji.trim().ifBlank { "\u2728" },
            isBuiltIn = false,
            createdAt = now,
            updatedAt = now,
        )
        quoteRepository.upsertPool(pool)
        return pool
    }

    suspend fun updateCustomPool(
        poolId: String,
        name: String,
        emoji: String,
        description: String = "",
    ): QuotePool? {
        val existing = quoteRepository.getPoolById(poolId) ?: return null
        if (existing.isBuiltIn) return existing
        val cleanName = name.trim()
        require(cleanName.isNotEmpty()) { "Pool name cannot be empty" }
        val updated = existing.copy(
            name = cleanName,
            description = description.trim(),
            emoji = emoji.trim().ifBlank { "\u2728" },
            updatedAt = System.currentTimeMillis(),
        )
        quoteRepository.upsertPool(updated)
        return updated
    }

    suspend fun deleteCustomPool(poolId: String) {
        quoteRepository.deletePoolWithQuotes(poolId)
    }

    suspend fun duplicateBuiltInAsCustom(
        pack: QuotePack,
        newName: String = "${pack.name} (Copy)",
    ): QuotePool {
        val customPool = createCustomPool(
            name = newName,
            emoji = pack.emoji,
            description = pack.description,
        )
        val quotes = pack.quotes.map { it.copy(id = 0, category = customPool.id) }
        if (quotes.isNotEmpty()) {
            quoteRepository.installOrReplacePool(customPool, quotes)
        }
        return customPool
    }

    suspend fun addQuote(poolId: String, text: String, author: String): Long {
        val cleanText = text.trim()
        require(cleanText.isNotEmpty()) { "Quote text cannot be empty" }
        val id = quoteRepository.insertQuote(
            Quote(
                text = cleanText,
                author = author.trim(),
                category = poolId,
            ),
        )
        touchPoolUpdatedAt(poolId)
        return id
    }

    suspend fun bulkAddQuotes(poolId: String, rawText: String): Int {
        val parsed = QuoteImportExport.parseBulkText(rawText, category = poolId)
        if (parsed.isEmpty()) return 0
        val existingKeys = quoteRepository.getQuotesByCategoryOnce(poolId)
            .map { "${it.text.trim().lowercase()}|${it.author.trim().lowercase()}" }
            .toSet()
        val toInsert = parsed.filter {
            "${it.text.trim().lowercase()}|${it.author.trim().lowercase()}" !in existingKeys
        }
        if (toInsert.isNotEmpty()) {
            quoteRepository.seedQuotes(toInsert)
            touchPoolUpdatedAt(poolId)
        }
        return toInsert.size
    }

    suspend fun updateQuote(quote: Quote) {
        val cleanText = quote.text.trim()
        require(cleanText.isNotEmpty()) { "Quote text cannot be empty" }
        quoteRepository.updateQuote(
            quote.copy(
                text = cleanText,
                author = quote.author.trim(),
            ),
        )
        touchPoolUpdatedAt(quote.category)
    }

    suspend fun deleteQuote(quoteId: Long) {
        quoteRepository.deleteQuote(quoteId)
    }

    suspend fun importPool(parsed: ParsedQuotePoolImport): QuotePool =
        importOrMergePool(parsed).pool

    /**
     * Merges non-duplicate quotes directly into an existing custom pool.
     * Returns null if the pool does not exist or is built-in.
     */
    suspend fun mergeIntoPool(poolId: String, quotes: List<Quote>): ImportPoolResult? {
        val pool = quoteRepository.getPoolById(poolId)?.takeIf { !it.isBuiltIn } ?: return null
        return mergeQuotesIntoPool(pool, quotes)
    }

    /**
     * Imports a parsed pool. If a custom pool with the same name (case-insensitive) already exists,
     * merges only non-duplicate quotes into it; otherwise creates a new custom pool.
     */
    suspend fun importOrMergePool(parsed: ParsedQuotePoolImport): ImportPoolResult {
        val targetName = parsed.name.trim()
        val matchingCustom = quoteRepository.getAllPoolsOnce()
            .firstOrNull { !it.isBuiltIn && it.name.trim().equals(targetName, ignoreCase = true) }

        if (matchingCustom != null) {
            return mergeQuotesIntoPool(matchingCustom, parsed.quotes)
        }

        val pool = createCustomPool(
            name = parsed.name,
            emoji = parsed.emoji,
            description = parsed.description,
        )
        val normalizedQuotes = parsed.quotes.map { it.copy(id = 0, category = pool.id) }
        quoteRepository.installOrReplacePool(
            pool = pool,
            quotes = normalizedQuotes,
        )
        return ImportPoolResult(
            pool = pool,
            addedCount = normalizedQuotes.size,
            mergedIntoExisting = false,
        )
    }

    private suspend fun mergeQuotesIntoPool(pool: QuotePool, quotes: List<Quote>): ImportPoolResult {
        val existingKeys = quoteRepository.getQuotesByCategoryOnce(pool.id)
            .map { "${it.text.trim().lowercase()}|${it.author.trim().lowercase()}" }
            .toMutableSet()
        val newQuotes = quotes.mapNotNull { quote ->
            val cleanText = quote.text.trim()
            val cleanAuthor = quote.author.trim()
            if (cleanText.isEmpty()) return@mapNotNull null
            val key = "${cleanText.lowercase()}|${cleanAuthor.lowercase()}"
            if (existingKeys.add(key)) {
                Quote(text = cleanText, author = cleanAuthor, category = pool.id)
            } else {
                null
            }
        }
        if (newQuotes.isNotEmpty()) {
            quoteRepository.seedQuotes(newQuotes)
            touchPoolUpdatedAt(pool.id)
        }
        return ImportPoolResult(
            pool = pool,
            addedCount = newQuotes.size,
            mergedIntoExisting = true,
        )
    }

    suspend fun exportPoolAsJson(pool: QuotePool): String {
        val quotes = quoteRepository.getQuotesByCategoryOnce(pool.id)
        return QuoteImportExport.exportPoolAsJson(pool, quotes)
    }

    suspend fun exportPoolAsCsv(pool: QuotePool): String {
        val quotes = quoteRepository.getQuotesByCategoryOnce(pool.id)
        return QuoteImportExport.exportPoolAsCsv(quotes)
    }

    suspend fun exportPoolAsText(pool: QuotePool): String {
        val quotes = quoteRepository.getQuotesByCategoryOnce(pool.id)
        return QuoteImportExport.exportPoolAsText(pool, quotes)
    }

    private suspend fun touchPoolUpdatedAt(poolId: String) {
        val existing = quoteRepository.getPoolById(poolId) ?: return
        quoteRepository.upsertPool(existing.copy(updatedAt = System.currentTimeMillis()))
    }
}
