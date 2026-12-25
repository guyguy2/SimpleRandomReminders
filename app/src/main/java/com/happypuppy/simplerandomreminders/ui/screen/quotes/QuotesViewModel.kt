package com.happypuppy.simplerandomreminders.ui.screen.quotes

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.happypuppy.simplerandomreminders.data.repository.QuoteRepository
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePack
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolWithCount
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteExportFormat
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteImportExport
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteLibraryManager
import com.happypuppy.simplerandomreminders.util.ReminderBackupExporter
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

enum class QuotesTab {
    LIBRARY,
    BUILT_IN_PACKS,
}

sealed interface QuotesEvent {
    data class PackInstalled(val name: String) : QuotesEvent
    data class PackRemoved(val name: String) : QuotesEvent
    data class AllPacksInstalled(val count: Int) : QuotesEvent
    data class PoolCopied(val newPoolName: String) : QuotesEvent
    data class PoolCreated(val name: String) : QuotesEvent
    data object PoolDeleted : QuotesEvent
    data class BulkAdded(val count: Int) : QuotesEvent
    data class PoolImported(val name: String, val count: Int) : QuotesEvent
    data class PoolMerged(val name: String, val addedCount: Int) : QuotesEvent
    data class PoolsImported(val poolCount: Int, val quoteCount: Int) : QuotesEvent
    data object PoolExported : QuotesEvent
    data object SampleCsvSaved : QuotesEvent
    data class PoolTextCopied(val text: String) : QuotesEvent
    data object ClipboardEmpty : QuotesEvent
    data object ImportFailed : QuotesEvent
    data object ExportFailed : QuotesEvent
}

data class QuotesUiState(
    val quotes: List<Quote> = emptyList(),
    val installedPools: List<QuotePoolWithCount> = emptyList(),
    val availablePacks: List<QuotePack> = emptyList(),
    val selectedCategory: String? = null,
    val searchQuery: String = "",
    val activeTab: QuotesTab = QuotesTab.LIBRARY,
    val isLoaded: Boolean = false,
) {
    val installedPoolIds: Set<String>
        get() = installedPools.map { it.pool.id }.toSet()

    val selectedPoolWithCount: QuotePoolWithCount?
        get() = selectedCategory?.let { id -> installedPools.firstOrNull { it.pool.id == id } }

    val totalInstalledQuotes: Int
        get() = installedPools.sumOf { it.quoteCount }

    val allBuiltInInstalled: Boolean
        get() = availablePacks.isNotEmpty() && availablePacks.all { it.id in installedPoolIds }
}

@HiltViewModel
class QuotesViewModel @Inject constructor(
    private val quoteRepository: QuoteRepository,
    private val quoteLibraryManager: QuoteLibraryManager,
    private val backupExporter: ReminderBackupExporter,
) : ViewModel() {

    private val selectedCategory = MutableStateFlow<String?>(null)
    private val searchQuery = MutableStateFlow("")
    private val activeTab = MutableStateFlow(QuotesTab.LIBRARY)
    private val availablePacks = MutableStateFlow<List<QuotePack>>(emptyList())
    private val isLoaded = MutableStateFlow(false)

    private val _events = Channel<QuotesEvent>(Channel.BUFFERED)
    val events = _events.receiveAsFlow()

    init {
        initialize()
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    private val quotes = combine(selectedCategory, searchQuery) { category, query ->
        Pair(category, query)
    }.flatMapLatest { (category, query) ->
        when {
            query.isNotBlank() && category != null -> quoteRepository.searchQuotesInCategory(category, query)
            query.isNotBlank() -> quoteRepository.searchQuotes(query)
            category != null -> quoteRepository.getQuotesByCategory(category)
            else -> quoteRepository.getAllQuotes()
        }
    }

    private val installedPools = quoteRepository.getPoolsWithCounts()

    val uiState: StateFlow<QuotesUiState> = combine(
        combine(quotes, installedPools, availablePacks) { q, p, a -> Triple(q, p, a) },
        combine(selectedCategory, searchQuery, activeTab, isLoaded) { c, s, t, l -> Quad(c, s, t, l) },
    ) { (quoteList, poolList, packList), (category, query, tab, loaded) ->
        val validCategory = if (category != null && poolList.any { it.pool.id == category }) category else null
        QuotesUiState(
            quotes = quoteList,
            installedPools = poolList,
            availablePacks = packList,
            selectedCategory = validCategory,
            searchQuery = query,
            activeTab = tab,
            isLoaded = loaded,
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), QuotesUiState())

    private data class Quad<A, B, C, D>(val first: A, val second: B, val third: C, val fourth: D)

    private fun initialize() {
        viewModelScope.launch {
            quoteLibraryManager.ensureInitialized()
            availablePacks.value = quoteLibraryManager.loadAvailableBuiltInPacks()
            isLoaded.value = true
        }
    }

    fun onTabSelected(tab: QuotesTab) {
        activeTab.value = tab
    }

    fun onCategorySelected(category: String?) {
        selectedCategory.value = category
    }

    fun onSearchQueryChanged(query: String) {
        searchQuery.value = query
    }

    fun installPack(pack: QuotePack) {
        viewModelScope.launch {
            if (quoteLibraryManager.installBuiltInPack(pack.id)) {
                _events.send(QuotesEvent.PackInstalled(pack.name))
            }
        }
    }

    fun installAllPacks() {
        viewModelScope.launch {
            val installedIds = uiState.value.installedPoolIds
            val toInstall = availablePacks.value.filter { it.id !in installedIds }
            toInstall.forEach { quoteLibraryManager.installBuiltInPack(it.id) }
            if (toInstall.isNotEmpty()) {
                _events.send(QuotesEvent.AllPacksInstalled(toInstall.size))
            }
        }
    }

    fun removeBuiltInPack(packId: String, name: String) {
        viewModelScope.launch {
            quoteLibraryManager.removeBuiltInPack(packId)
            if (selectedCategory.value == packId) {
                selectedCategory.value = null
            }
            _events.send(QuotesEvent.PackRemoved(name))
        }
    }

    fun duplicatePackToCustom(pack: QuotePack) {
        viewModelScope.launch {
            val created = quoteLibraryManager.duplicateBuiltInAsCustom(pack)
            selectedCategory.value = created.id
            activeTab.value = QuotesTab.LIBRARY
            _events.send(QuotesEvent.PoolCopied(created.name))
        }
    }

    fun createCustomPool(name: String, emoji: String, description: String) {
        viewModelScope.launch {
            val pool = quoteLibraryManager.createCustomPool(name, emoji, description)
            selectedCategory.value = pool.id
            activeTab.value = QuotesTab.LIBRARY
            _events.send(QuotesEvent.PoolCreated(pool.name))
        }
    }

    fun updateCustomPool(poolId: String, name: String, emoji: String, description: String) {
        viewModelScope.launch {
            quoteLibraryManager.updateCustomPool(poolId, name, emoji, description)
        }
    }

    fun deletePool(pool: QuotePool) {
        viewModelScope.launch {
            if (pool.isBuiltIn) {
                quoteLibraryManager.removeBuiltInPack(pool.id)
                _events.send(QuotesEvent.PackRemoved(pool.name))
            } else {
                quoteLibraryManager.deleteCustomPool(pool.id)
                _events.send(QuotesEvent.PoolDeleted)
            }
            if (selectedCategory.value == pool.id) {
                selectedCategory.value = null
            }
        }
    }

    fun addQuote(poolId: String, text: String, author: String) {
        viewModelScope.launch {
            quoteLibraryManager.addQuote(poolId, text, author)
        }
    }

    fun bulkAddQuotes(poolId: String, rawText: String) {
        viewModelScope.launch {
            val added = quoteLibraryManager.bulkAddQuotes(poolId, rawText)
            _events.send(QuotesEvent.BulkAdded(added))
        }
    }

    fun updateQuote(quote: Quote) {
        viewModelScope.launch {
            quoteLibraryManager.updateQuote(quote)
        }
    }

    fun deleteQuote(quoteId: Long) {
        viewModelScope.launch {
            quoteLibraryManager.deleteQuote(quoteId)
        }
    }

    fun importPoolFromUri(
        uri: Uri,
        fallbackName: String = "Imported Pool",
        fileExtension: String = "",
        targetPoolId: String? = null,
    ) = importPoolFromUriString(uri.toString(), fallbackName, fileExtension, targetPoolId)

    fun importPoolFromUriString(
        uriString: String,
        fallbackName: String = "Imported Pool",
        fileExtension: String = "",
        targetPoolId: String? = null,
    ) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val content = backupExporter.readText(uriString)
                        ?: throw IllegalArgumentException("Unreadable file")
                    val parsedList = QuoteImportExport.parseImportedPools(
                        rawContent = content,
                        fallbackName = fallbackName,
                        fileExtension = fileExtension,
                    )
                    val imported = parsedList.map { parsed ->
                        val directMerge = if (
                            targetPoolId != null &&
                            parsedList.size == 1 &&
                            !parsed.hasExplicitPoolColumn
                        ) {
                            quoteLibraryManager.mergeIntoPool(targetPoolId, parsed.quotes)
                        } else {
                            null
                        }
                        directMerge ?: quoteLibraryManager.importOrMergePool(parsed)
                    }
                    imported
                }
            }.onSuccess { imported ->
                val first = imported.firstOrNull() ?: return@onSuccess
                selectedCategory.value = first.pool.id
                activeTab.value = QuotesTab.LIBRARY
                if (imported.size == 1) {
                    if (first.mergedIntoExisting) {
                        _events.send(QuotesEvent.PoolMerged(first.pool.name, first.addedCount))
                    } else {
                        _events.send(QuotesEvent.PoolImported(first.pool.name, first.addedCount))
                    }
                } else {
                    val totalQuotes = imported.sumOf { it.addedCount }
                    _events.send(QuotesEvent.PoolsImported(imported.size, totalQuotes))
                }
            }.onFailure {
                _events.send(QuotesEvent.ImportFailed)
            }
        }
    }

    fun saveSampleCsvToUri(uri: Uri) = saveSampleCsvToUriString(uri.toString())

    fun saveSampleCsvToUriString(uriString: String) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    backupExporter.writeText(uriString, QuoteImportExport.sampleCsvTemplate())
                }
            }.onSuccess {
                _events.send(QuotesEvent.SampleCsvSaved)
            }.onFailure {
                _events.send(QuotesEvent.ExportFailed)
            }
        }
    }

    fun requestCopyPoolToClipboard(pool: QuotePool) {
        viewModelScope.launch {
            val text = withContext(Dispatchers.IO) {
                quoteLibraryManager.exportPoolAsText(pool)
            }
            if (text.isNotBlank()) {
                _events.send(QuotesEvent.PoolTextCopied(text))
            }
        }
    }

    fun notifyClipboardEmpty() {
        viewModelScope.launch {
            _events.send(QuotesEvent.ClipboardEmpty)
        }
    }

    fun notifyExportFailed() {
        viewModelScope.launch {
            _events.send(QuotesEvent.ExportFailed)
        }
    }

    fun exportPoolByIdToUri(poolId: String, uri: Uri, format: QuoteExportFormat) =
        exportPoolByIdToUriString(poolId, uri.toString(), format)

    fun exportPoolByIdToUriString(poolId: String, uriString: String, format: QuoteExportFormat) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val pool = quoteRepository.getPoolById(poolId)
                        ?: throw IllegalArgumentException("Pool not found")
                    val content = when (format) {
                        QuoteExportFormat.JSON -> quoteLibraryManager.exportPoolAsJson(pool)
                        QuoteExportFormat.CSV -> quoteLibraryManager.exportPoolAsCsv(pool)
                        QuoteExportFormat.TEXT -> quoteLibraryManager.exportPoolAsText(pool)
                    }
                    backupExporter.writeText(uriString, content)
                }
            }.onSuccess {
                _events.send(QuotesEvent.PoolExported)
            }.onFailure {
                _events.send(QuotesEvent.ExportFailed)
            }
        }
    }

    fun exportPoolToUri(pool: QuotePool, uri: Uri, format: QuoteExportFormat) =
        exportPoolToUriString(pool, uri.toString(), format)

    fun exportPoolToUriString(pool: QuotePool, uriString: String, format: QuoteExportFormat) {
        viewModelScope.launch {
            runCatching {
                withContext(Dispatchers.IO) {
                    val content = when (format) {
                        QuoteExportFormat.JSON -> quoteLibraryManager.exportPoolAsJson(pool)
                        QuoteExportFormat.CSV -> quoteLibraryManager.exportPoolAsCsv(pool)
                        QuoteExportFormat.TEXT -> quoteLibraryManager.exportPoolAsText(pool)
                    }
                    backupExporter.writeText(uriString, content)
                }
            }.onSuccess {
                _events.send(QuotesEvent.PoolExported)
            }.onFailure {
                _events.send(QuotesEvent.ExportFailed)
            }
        }
    }
}
