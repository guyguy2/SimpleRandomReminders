package com.happypuppy.simplerandomreminders.ui.screen.quotes

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteOutline
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.FileUpload
import androidx.compose.material.icons.filled.LibraryAdd
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Upload
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePack
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolWithCount
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteExportFormat
import com.happypuppy.simplerandomreminders.ui.components.YappTopBar
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing
import com.happypuppy.simplerandomreminders.ui.theme.LocalIsDarkTheme
import com.happypuppy.simplerandomreminders.ui.theme.SimpleRandomRemindersTheme

@Composable
fun QuotesScreen(
    onNavigateBack: () -> Unit,
    onAddAsReminder: (String) -> Unit,
    onUsePackAsRotatingReminder: (categoryId: String, title: String, emoji: String) -> Unit,
    modifier: Modifier = Modifier,
    viewModel: QuotesViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val resources = LocalResources.current
    val snackbarHostState = remember { SnackbarHostState() }

    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var showCreatePoolDialog by rememberSaveable { mutableStateOf(false) }
    var editingPool by remember { mutableStateOf<QuotePool?>(null) }
    var deletingPool by remember { mutableStateOf<Pair<QuotePool, Int>?>(null) }
    var addQuotePoolId by rememberSaveable { mutableStateOf<String?>(null) }
    var editingQuote by remember { mutableStateOf<Quote?>(null) }
    var bulkPastePoolId by rememberSaveable { mutableStateOf<String?>(null) }
    var pendingExportPool by remember { mutableStateOf<Pair<QuotePool, QuoteExportFormat>?>(null) }

    val importPoolLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument(),
    ) { uri ->
        if (uri != null) {
            val (fallbackName, extension) = resolveFileNameAndExtension(context, uri)
            viewModel.importPoolFromUri(uri, fallbackName, extension)
        }
    }

    val exportJsonLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(QuoteExportFormat.JSON.mimeType),
    ) { uri ->
        val target = pendingExportPool
        pendingExportPool = null
        if (uri != null && target != null) {
            viewModel.exportPoolToUri(target.first, uri, QuoteExportFormat.JSON)
        }
    }

    val exportCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(QuoteExportFormat.CSV.mimeType),
    ) { uri ->
        val target = pendingExportPool
        pendingExportPool = null
        if (uri != null && target != null) {
            viewModel.exportPoolToUri(target.first, uri, QuoteExportFormat.CSV)
        }
    }

    val exportTextLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(QuoteExportFormat.TEXT.mimeType),
    ) { uri ->
        val target = pendingExportPool
        pendingExportPool = null
        if (uri != null && target != null) {
            viewModel.exportPoolToUri(target.first, uri, QuoteExportFormat.TEXT)
        }
    }

    val sampleCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument(QuoteExportFormat.CSV.mimeType),
    ) { uri ->
        if (uri != null) {
            viewModel.saveSampleCsvToUri(uri)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            val message = when (event) {
                is QuotesEvent.PackInstalled ->
                    resources.getString(R.string.quotes_toast_pack_installed, event.name)
                is QuotesEvent.PackRemoved ->
                    resources.getString(R.string.quotes_toast_pack_removed, event.name)
                is QuotesEvent.AllPacksInstalled ->
                    resources.getQuantityString(R.plurals.quotes_toast_all_installed, event.count, event.count)
                is QuotesEvent.PoolCopied ->
                    resources.getString(R.string.quotes_toast_pool_copied, event.newPoolName)
                is QuotesEvent.PoolCreated ->
                    resources.getString(R.string.quotes_toast_pool_created, event.name)
                QuotesEvent.PoolDeleted ->
                    resources.getString(R.string.quotes_toast_pool_deleted)
                is QuotesEvent.BulkAdded ->
                    if (event.count > 0) {
                        resources.getQuantityString(R.plurals.quotes_toast_bulk_added, event.count, event.count)
                    } else {
                        resources.getString(R.string.quotes_toast_bulk_none_added)
                    }
                is QuotesEvent.PoolImported ->
                    resources.getString(R.string.quotes_toast_imported, event.name, event.count)
                is QuotesEvent.PoolMerged ->
                    if (event.addedCount > 0) {
                        resources.getString(R.string.quotes_toast_merged, event.name, event.addedCount)
                    } else {
                        resources.getString(R.string.quotes_toast_merged_none, event.name)
                    }
                is QuotesEvent.PoolsImported ->
                    resources.getString(R.string.quotes_toast_pools_imported, event.poolCount, event.quoteCount)
                QuotesEvent.PoolExported ->
                    resources.getString(R.string.quotes_toast_exported)
                QuotesEvent.SampleCsvSaved ->
                    resources.getString(R.string.quotes_toast_sample_csv_saved)
                is QuotesEvent.PoolTextCopied -> {
                    val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                    clipboard?.setPrimaryClip(ClipData.newPlainText("quote_pool", event.text))
                    resources.getString(R.string.quotes_toast_copied_clipboard)
                }
                QuotesEvent.ClipboardEmpty ->
                    resources.getString(R.string.quotes_toast_clipboard_empty)
                QuotesEvent.ImportFailed ->
                    resources.getString(R.string.quotes_error_import)
                QuotesEvent.ExportFailed ->
                    resources.getString(R.string.quotes_error_export)
            }
            snackbarHostState.showSnackbar(message)
        }
    }

    QuotesScreenContent(
        uiState = uiState,
        searchExpanded = searchExpanded,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onTabSelected = viewModel::onTabSelected,
        onToggleSearch = {
            if (searchExpanded) {
                searchExpanded = false
                viewModel.onSearchQueryChanged("")
            } else {
                searchExpanded = true
                viewModel.onTabSelected(QuotesTab.LIBRARY)
            }
        },
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onCategorySelected = viewModel::onCategorySelected,
        onAddAsReminder = onAddAsReminder,
        onUsePackAsRotatingReminder = onUsePackAsRotatingReminder,
        onCreatePoolClick = { showCreatePoolDialog = true },
        onImportPoolClick = {
            importPoolLauncher.launch(
                arrayOf(
                    "application/json",
                    "text/csv",
                    "text/comma-separated-values",
                    "application/csv",
                    "text/plain",
                    "*/*",
                ),
            )
        },
        onDownloadSampleCsvClick = { sampleCsvLauncher.launch("quote_pool_sample.csv") },
        onCopyPoolToClipboardClick = viewModel::requestCopyPoolToClipboard,
        onEditPoolClick = { editingPool = it },
        onDeletePoolClick = { pool, count -> deletingPool = pool to count },
        onAddQuoteClick = { poolId -> addQuotePoolId = poolId },
        onBulkPasteClick = { poolId -> bulkPastePoolId = poolId },
        onEditQuoteClick = { editingQuote = it },
        onDeleteQuoteClick = { viewModel.deleteQuote(it.id) },
        onExportPoolClick = { pool, format ->
            pendingExportPool = pool to format
            val fileName = "${sanitizeFileName(pool.name)}.${format.extension}"
            when (format) {
                QuoteExportFormat.JSON -> exportJsonLauncher.launch(fileName)
                QuoteExportFormat.CSV -> exportCsvLauncher.launch(fileName)
                QuoteExportFormat.TEXT -> exportTextLauncher.launch(fileName)
            }
        },
        onInstallPackClick = viewModel::installPack,
        onInstallAllPacksClick = viewModel::installAllPacks,
        onRemoveBuiltInPackClick = { pack -> viewModel.removeBuiltInPack(pack.id, pack.name) },
        onDuplicatePackClick = viewModel::duplicatePackToCustom,
        modifier = modifier,
    )

    if (showCreatePoolDialog) {
        CreateEditPoolDialog(
            initialPool = null,
            onDismiss = { showCreatePoolDialog = false },
            onConfirm = { name, emoji, description ->
                showCreatePoolDialog = false
                viewModel.createCustomPool(name, emoji, description)
            },
        )
    }

    editingPool?.let { pool ->
        CreateEditPoolDialog(
            initialPool = pool,
            onDismiss = { editingPool = null },
            onConfirm = { name, emoji, description ->
                editingPool = null
                viewModel.updateCustomPool(pool.id, name, emoji, description)
            },
        )
    }

    deletingPool?.let { (pool, count) ->
        DeletePoolConfirmDialog(
            pool = pool,
            quoteCount = count,
            onDismiss = { deletingPool = null },
            onConfirm = {
                deletingPool = null
                viewModel.deletePool(pool)
            },
        )
    }

    addQuotePoolId?.let { poolId ->
        AddEditQuoteDialog(
            initialQuote = null,
            onDismiss = { addQuotePoolId = null },
            onConfirm = { text, author ->
                addQuotePoolId = null
                viewModel.addQuote(poolId, text, author)
            },
        )
    }

    editingQuote?.let { quote ->
        AddEditQuoteDialog(
            initialQuote = quote,
            onDismiss = { editingQuote = null },
            onConfirm = { text, author ->
                editingQuote = null
                viewModel.updateQuote(quote.copy(text = text, author = author))
            },
        )
    }

    bulkPastePoolId?.let { poolId ->
        BulkPasteQuotesDialog(
            poolId = poolId,
            onReadClipboard = {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                clipboard?.primaryClip?.getItemAt(0)?.coerceToText(context)?.toString()
            },
            onClipboardEmpty = viewModel::notifyClipboardEmpty,
            onDismiss = { bulkPastePoolId = null },
            onConfirm = { rawText ->
                bulkPastePoolId = null
                viewModel.bulkAddQuotes(poolId, rawText)
            },
        )
    }
}

@Composable
internal fun QuotesScreenContent(
    uiState: QuotesUiState,
    searchExpanded: Boolean,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onTabSelected: (QuotesTab) -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onAddAsReminder: (String) -> Unit,
    onUsePackAsRotatingReminder: (categoryId: String, title: String, emoji: String) -> Unit,
    onCreatePoolClick: () -> Unit,
    onImportPoolClick: () -> Unit,
    onDownloadSampleCsvClick: () -> Unit,
    onCopyPoolToClipboardClick: (QuotePool) -> Unit,
    onEditPoolClick: (QuotePool) -> Unit,
    onDeletePoolClick: (QuotePool, Int) -> Unit,
    onAddQuoteClick: (String) -> Unit,
    onBulkPasteClick: (String) -> Unit,
    onEditQuoteClick: (Quote) -> Unit,
    onDeleteQuoteClick: (Quote) -> Unit,
    onExportPoolClick: (QuotePool, QuoteExportFormat) -> Unit,
    onInstallPackClick: (QuotePack) -> Unit,
    onInstallAllPacksClick: () -> Unit,
    onRemoveBuiltInPackClick: (QuotePack) -> Unit,
    onDuplicatePackClick: (QuotePack) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = LocalIsDarkTheme.current
    var showOverflowMenu by remember { mutableStateOf(false) }

    val customPoolIds = remember(uiState.installedPools) {
        uiState.installedPools.filter { !it.pool.isBuiltIn }.map { it.pool.id }.toSet()
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            YappTopBar(
                title = stringResource(R.string.quotes_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (uiState.activeTab == QuotesTab.LIBRARY) {
                        IconButton(onClick = onToggleSearch) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                                contentDescription = stringResource(
                                    if (searchExpanded) R.string.cd_close_search else R.string.cd_search,
                                ),
                            )
                        }
                    }
                    Box {
                        IconButton(onClick = { showOverflowMenu = true }) {
                            Icon(
                                imageVector = Icons.Default.MoreVert,
                                contentDescription = stringResource(R.string.cd_quotes_more_options),
                            )
                        }
                        DropdownMenu(
                            expanded = showOverflowMenu,
                            onDismissRequest = { showOverflowMenu = false },
                        ) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.quotes_create_pool)) },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onCreatePoolClick()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.quotes_import_pool)) },
                                leadingIcon = { Icon(Icons.Default.FileUpload, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onImportPoolClick()
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.quotes_sample_csv)) },
                                leadingIcon = { Icon(Icons.Default.Download, contentDescription = null) },
                                onClick = {
                                    showOverflowMenu = false
                                    onDownloadSampleCsvClick()
                                },
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            if (uiState.activeTab == QuotesTab.LIBRARY) {
                FloatingActionButton(onClick = onCreatePoolClick) {
                    Icon(
                        imageVector = Icons.Default.Add,
                        contentDescription = stringResource(R.string.cd_quotes_new_pool),
                    )
                }
            }
        },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = AppSpacing.maxContentWidth),
                contentPadding = PaddingValues(
                    start = AppSpacing.lg,
                    top = AppSpacing.sm,
                    end = AppSpacing.lg,
                    bottom = 96.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                item(key = "quotes-tabs") {
                    SingleChoiceSegmentedButtonRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = AppSpacing.xs),
                    ) {
                        val tabs = listOf(
                            QuotesTab.LIBRARY to stringResource(R.string.quotes_tab_library),
                            QuotesTab.BUILT_IN_PACKS to stringResource(R.string.quotes_tab_store),
                        )
                        tabs.forEachIndexed { index, (tab, label) ->
                            SegmentedButton(
                                selected = uiState.activeTab == tab,
                                onClick = { onTabSelected(tab) },
                                shape = SegmentedButtonDefaults.itemShape(index = index, count = tabs.size),
                                label = {
                                    Text(
                                        text = label,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                },
                            )
                        }
                    }
                }

                if (uiState.activeTab == QuotesTab.BUILT_IN_PACKS) {
                    item(key = "store-header") {
                        BuiltInStoreHeader(
                            allInstalled = uiState.allBuiltInInstalled,
                            isDark = isDark,
                            onInstallAll = onInstallAllPacksClick,
                        )
                    }
                    items(items = uiState.availablePacks, key = { "store-${it.id}" }) { pack ->
                        BuiltInPackStoreCard(
                            pack = pack,
                            isInstalled = pack.id in uiState.installedPoolIds,
                            isDark = isDark,
                            onInstall = { onInstallPackClick(pack) },
                            onRemove = { onRemoveBuiltInPackClick(pack) },
                            onCopyToCustom = { onDuplicatePackClick(pack) },
                        )
                    }
                } else {
                    if (searchExpanded) {
                        item(key = "quotes-search") {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchQueryChanged,
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text(stringResource(R.string.quotes_search_placeholder)) },
                                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                                trailingIcon = {
                                    if (uiState.searchQuery.isNotEmpty()) {
                                        IconButton(onClick = { onSearchQueryChanged("") }) {
                                            Icon(
                                                imageVector = Icons.Default.Close,
                                                contentDescription = stringResource(R.string.action_clear_search),
                                            )
                                        }
                                    }
                                },
                                singleLine = true,
                                shape = MaterialTheme.shapes.extraLarge,
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = { keyboardController?.hide() },
                                ),
                            )
                        }
                    }

                    if (uiState.installedPools.isNotEmpty()) {
                        item(key = "quotes-categories") {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            ) {
                                FilterChip(
                                    selected = uiState.selectedCategory == null,
                                    onClick = { onCategorySelected(null) },
                                    label = { Text(stringResource(R.string.quotes_category_all)) },
                                )
                                uiState.installedPools.forEach { entry ->
                                    FilterChip(
                                        selected = uiState.selectedCategory == entry.pool.id,
                                        onClick = { onCategorySelected(entry.pool.id) },
                                        leadingIcon = {
                                            Text(
                                                text = entry.pool.emoji,
                                                style = MaterialTheme.typography.labelLarge,
                                                modifier = Modifier.clearAndSetSemantics {},
                                            )
                                        },
                                        label = { Text(entry.pool.name) },
                                    )
                                }
                            }
                        }
                    }

                    if (uiState.isLoaded && uiState.installedPools.isEmpty() && uiState.searchQuery.isBlank()) {
                        item(key = "quotes-library-empty") {
                            EmptyLibraryState(
                                onCreatePool = onCreatePoolClick,
                                onBrowseBuiltIn = { onTabSelected(QuotesTab.BUILT_IN_PACKS) },
                            )
                        }
                    } else {
                        if (uiState.searchQuery.isBlank() && uiState.installedPools.isNotEmpty()) {
                            item(key = "quotes-pack-banner") {
                                val selected = uiState.selectedPoolWithCount
                                val allPacksTitle = stringResource(R.string.quotes_all_packs_title)
                                val allPacksDescription = stringResource(R.string.quotes_all_packs_description)
                                val bannerTitle = selected?.pool?.name ?: allPacksTitle
                                val bannerDescription = selected?.pool?.description?.ifBlank { null }
                                    ?: if (selected == null) allPacksDescription else ""
                                val bannerEmoji = selected?.pool?.emoji ?: "\u2728"
                                val bannerCount = selected?.quoteCount ?: uiState.totalInstalledQuotes
                                val categoryId = selected?.pool?.id ?: QuotePoolCategory.ALL
                                val matchingBuiltInPack = selected?.pool?.takeIf { it.isBuiltIn }
                                    ?.let { pool -> uiState.availablePacks.firstOrNull { it.id == pool.id } }

                                QuotePackBanner(
                                    emoji = bannerEmoji,
                                    title = bannerTitle,
                                    description = bannerDescription,
                                    quoteCount = bannerCount,
                                    selectedPool = selected?.pool,
                                    isDark = isDark,
                                    onUseAsRotatingReminder = {
                                        onUsePackAsRotatingReminder(
                                            categoryId,
                                            if (selected != null) selected.pool.name else "",
                                            bannerEmoji,
                                        )
                                    },
                                    onAddQuote = selected?.pool?.let { pool ->
                                        { onAddQuoteClick(pool.id) }
                                    },
                                    onBulkPaste = selected?.pool?.let { pool ->
                                        { onBulkPasteClick(pool.id) }
                                    },
                                    onCopyToCustom = matchingBuiltInPack?.let { pack ->
                                        { onDuplicatePackClick(pack) }
                                    },
                                    onExportPool = selected?.pool?.let { pool ->
                                        { format -> onExportPoolClick(pool, format) }
                                    },
                                    onCopyAllToClipboard = selected?.pool?.let { pool ->
                                        { onCopyPoolToClipboardClick(pool) }
                                    },
                                    onEditPool = selected?.pool?.takeIf { !it.isBuiltIn }?.let { pool ->
                                        { onEditPoolClick(pool) }
                                    },
                                    onDeletePool = selected?.let { entry ->
                                        { onDeletePoolClick(entry.pool, entry.quoteCount) }
                                    },
                                )
                            }
                        }

                        if (uiState.quotes.isEmpty() && uiState.searchQuery.isNotBlank()) {
                            item(key = "quotes-search-empty") {
                                EmptySearchState(onClearSearch = { onSearchQueryChanged("") })
                            }
                        } else if (uiState.quotes.isEmpty() && uiState.selectedPoolWithCount != null) {
                            val selectedPool = uiState.selectedPoolWithCount!!.pool
                            item(key = "quotes-pool-empty") {
                                EmptyPoolState(
                                    isCustom = !selectedPool.isBuiltIn,
                                    onAddQuote = { onAddQuoteClick(selectedPool.id) },
                                    onBulkPaste = { onBulkPasteClick(selectedPool.id) },
                                )
                            }
                        } else {
                            items(items = uiState.quotes, key = { it.id }) { quote ->
                                val isCustomQuote = quote.category in customPoolIds
                                QuoteCard(
                                    quote = quote,
                                    isCustomQuote = isCustomQuote,
                                    isDark = isDark,
                                    onAddAsReminder = { onAddAsReminder(quote.text) },
                                    onEdit = { onEditQuoteClick(quote) },
                                    onDelete = { onDeleteQuoteClick(quote) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BuiltInStoreHeader(
    allInstalled: Boolean,
    isDark: Boolean,
    onInstallAll: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            Text(
                text = stringResource(R.string.quotes_store_subtitle),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            if (allInstalled) {
                Text(
                    text = stringResource(R.string.quotes_all_installed),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
            } else {
                FilledTonalButton(
                    onClick = onInstallAll,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.sm))
                    Text(stringResource(R.string.quotes_install_all))
                }
            }
        }
    }
}

@Composable
private fun BuiltInPackStoreCard(
    pack: QuotePack,
    isInstalled: Boolean,
    isDark: Boolean,
    onInstall: () -> Unit,
    onRemove: () -> Unit,
    onCopyToCustom: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .clearAndSetSemantics {},
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = pack.emoji,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                    ) {
                        Text(
                            text = pack.name,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (isInstalled) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.primaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.quotes_badge_installed),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    Text(
                        text = pack.description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = pluralStringResource(R.plurals.quotes_pack_count, pack.quotes.size, pack.quotes.size),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(top = 2.dp),
                    )
                }
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm, Alignment.End),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                IconButton(
                    onClick = onCopyToCustom,
                    modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(R.string.cd_quotes_copy_pool),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                if (isInstalled) {
                    OutlinedButton(
                        onClick = onRemove,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.DeleteOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(AppSpacing.xs))
                        Text(stringResource(R.string.quotes_remove_pack))
                    }
                } else {
                    FilledTonalButton(
                        onClick = onInstall,
                        modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Default.Download,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(AppSpacing.xs))
                        Text(stringResource(R.string.quotes_install_pack))
                    }
                }
            }
        }
    }
}

@Composable
private fun QuoteCard(
    quote: Quote,
    isCustomQuote: Boolean,
    isDark: Boolean,
    onAddAsReminder: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        shape = MaterialTheme.shapes.medium,
    ) {
        Column(modifier = Modifier.padding(AppSpacing.lg)) {
            Text(
                text = stringResource(R.string.quotes_text_format, quote.text),
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                fontStyle = FontStyle.Italic,
            )
            if (quote.author.isNotBlank() && !quote.author.equals("Unknown", ignoreCase = true)) {
                Text(
                    text = stringResource(R.string.quotes_author_format, quote.author),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = AppSpacing.xs),
                )
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = AppSpacing.xs),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                TextButton(
                    onClick = onAddAsReminder,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(AppSpacing.xs))
                    Text(stringResource(R.string.quotes_add_as_reminder))
                }
                if (isCustomQuote) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onEdit,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.cd_quotes_edit_quote),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        IconButton(
                            onClick = onDelete,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.DeleteOutline,
                                contentDescription = stringResource(R.string.cd_quotes_delete_quote),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyLibraryState(
    onCreatePool: () -> Unit,
    onBrowseBuiltIn: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xxl, horizontal = AppSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        Icon(
            imageVector = Icons.Default.LibraryAdd,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.primary,
        )
        Text(
            text = stringResource(R.string.quotes_library_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.quotes_library_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(AppSpacing.sm))
        FilledTonalButton(
            onClick = onCreatePool,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(AppSpacing.sm))
            Text(stringResource(R.string.quotes_create_pool))
        }
        OutlinedButton(
            onClick = onBrowseBuiltIn,
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 48.dp),
        ) {
            Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(AppSpacing.sm))
            Text(stringResource(R.string.quotes_browse_built_in))
        }
    }
}

@Composable
private fun EmptyPoolState(
    isCustom: Boolean,
    onAddQuote: () -> Unit,
    onBulkPaste: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xl, horizontal = AppSpacing.lg),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        Text(
            text = stringResource(R.string.quotes_pool_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Text(
            text = stringResource(R.string.quotes_pool_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        if (isCustom) {
            Row(horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm)) {
                FilledTonalButton(
                    onClick = onAddQuote,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(AppSpacing.xs))
                    Text(stringResource(R.string.quotes_add_quote))
                }
                OutlinedButton(
                    onClick = onBulkPaste,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(modifier = Modifier.width(AppSpacing.xs))
                    Text(stringResource(R.string.quotes_bulk_paste))
                }
            }
        }
    }
}

@Composable
private fun EmptySearchState(onClearSearch: () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = AppSpacing.xxl, horizontal = AppSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(
            imageVector = Icons.Default.SearchOff,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(AppSpacing.md))
        Text(
            text = stringResource(R.string.quotes_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(AppSpacing.xs))
        Text(
            text = stringResource(R.string.quotes_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(AppSpacing.lg))
        OutlinedButton(onClick = onClearSearch) {
            Text(stringResource(R.string.action_clear_search))
        }
    }
}

@Composable
private fun QuotePackBanner(
    emoji: String,
    title: String,
    description: String,
    quoteCount: Int,
    selectedPool: QuotePool?,
    isDark: Boolean,
    onUseAsRotatingReminder: () -> Unit,
    onAddQuote: (() -> Unit)?,
    onBulkPaste: (() -> Unit)?,
    onCopyToCustom: (() -> Unit)?,
    onExportPool: ((QuoteExportFormat) -> Unit)?,
    onCopyAllToClipboard: (() -> Unit)?,
    onEditPool: (() -> Unit)?,
    onDeletePool: (() -> Unit)?,
    modifier: Modifier = Modifier,
) {
    var showExportMenu by remember { mutableStateOf(false) }

    Card(
        modifier = modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
        shape = MaterialTheme.shapes.large,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(AppSpacing.lg),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
            ) {
                Surface(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 44.dp, minHeight = 44.dp)
                        .clearAndSetSemantics {},
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Box(
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = emoji,
                            style = MaterialTheme.typography.titleLarge,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                    ) {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                        if (selectedPool != null) {
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = if (selectedPool.isBuiltIn) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.tertiaryContainer
                                },
                            ) {
                                Text(
                                    text = stringResource(
                                        if (selectedPool.isBuiltIn) {
                                            R.string.quotes_badge_built_in
                                        } else {
                                            R.string.quotes_badge_custom
                                        },
                                    ),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (selectedPool.isBuiltIn) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onTertiaryContainer
                                    },
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                    if (description.isNotBlank()) {
                        Text(
                            text = description,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    if (quoteCount > 0) {
                        Text(
                            text = pluralStringResource(R.plurals.quotes_pack_count, quoteCount, quoteCount),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                }
            }

            if (selectedPool != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!selectedPool.isBuiltIn && onAddQuote != null) {
                        IconButton(
                            onClick = onAddQuote,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = stringResource(R.string.cd_quotes_add_quote),
                            )
                        }
                    }
                    if (!selectedPool.isBuiltIn && onBulkPaste != null) {
                        IconButton(
                            onClick = onBulkPaste,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentPaste,
                                contentDescription = stringResource(R.string.cd_quotes_bulk_paste),
                            )
                        }
                    }
                    if (selectedPool.isBuiltIn && onCopyToCustom != null) {
                        IconButton(
                            onClick = onCopyToCustom,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.ContentCopy,
                                contentDescription = stringResource(R.string.cd_quotes_copy_pool),
                            )
                        }
                    }
                    if (onExportPool != null) {
                        Box {
                            IconButton(
                                onClick = { showExportMenu = true },
                                modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Default.Upload,
                                    contentDescription = stringResource(R.string.cd_quotes_export_pool),
                                )
                            }
                            DropdownMenu(
                                expanded = showExportMenu,
                                onDismissRequest = { showExportMenu = false },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.quotes_export_json)) },
                                    onClick = {
                                        showExportMenu = false
                                        onExportPool(QuoteExportFormat.JSON)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.quotes_export_csv)) },
                                    onClick = {
                                        showExportMenu = false
                                        onExportPool(QuoteExportFormat.CSV)
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.quotes_export_txt)) },
                                    onClick = {
                                        showExportMenu = false
                                        onExportPool(QuoteExportFormat.TEXT)
                                    },
                                )
                                if (onCopyAllToClipboard != null) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.quotes_copy_all)) },
                                        leadingIcon = { Icon(Icons.Default.ContentCopy, contentDescription = null) },
                                        onClick = {
                                            showExportMenu = false
                                            onCopyAllToClipboard()
                                        },
                                    )
                                }
                            }
                        }
                    }
                    if (onEditPool != null) {
                        IconButton(
                            onClick = onEditPool,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Edit,
                                contentDescription = stringResource(R.string.cd_quotes_edit_pool),
                            )
                        }
                    }
                    if (onDeletePool != null) {
                        IconButton(
                            onClick = onDeletePool,
                            modifier = Modifier.defaultMinSize(minWidth = 48.dp, minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = if (selectedPool.isBuiltIn) Icons.Default.DeleteOutline else Icons.Default.Delete,
                                contentDescription = stringResource(
                                    if (selectedPool.isBuiltIn) R.string.cd_quotes_remove_pack else R.string.cd_quotes_delete_pool,
                                ),
                                tint = MaterialTheme.colorScheme.error,
                            )
                        }
                    }
                }
            }

            FilledTonalButton(
                onClick = onUseAsRotatingReminder,
                modifier = Modifier
                    .fillMaxWidth()
                    .defaultMinSize(minHeight = 48.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.AutoAwesome,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(AppSpacing.sm))
                Text(stringResource(R.string.quotes_use_pack_as_reminder))
            }
        }
    }
}

private fun sanitizeFileName(name: String): String =
    name.lowercase()
        .replace(Regex("[^a-z0-9]+"), "_")
        .trim('_')
        .ifBlank { "quote_pool" }

private fun resolveFileNameAndExtension(context: Context, uri: Uri): Pair<String, String> {
    val cursor = runCatching {
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
    }.getOrNull()
    val rawName = cursor?.use {
        if (it.moveToFirst()) it.getString(0) else null
    }.orEmpty()
    val extension = rawName.substringAfterLast('.', missingDelimiterValue = "").lowercase()
    val baseName = rawName
        .substringBeforeLast('.')
        .replace('_', ' ')
        .trim()
        .takeIf { it.isNotEmpty() }
        ?: "Imported Pool"
    return baseName to extension
}

@PreviewLightDark
@Composable
private fun QuotesScreenPreview() {
    val sampleQuote = Quote(
        id = 1,
        text = "Small daily improvements over time lead to stunning results.",
        author = "Robin Sharma",
        category = "custom_focus",
    )
    SimpleRandomRemindersTheme(darkModePreference = DarkModePreference.SYSTEM, dynamicColor = false) {
        QuotesScreenContent(
            uiState = QuotesUiState(
                quotes = listOf(sampleQuote),
                installedPools = listOf(
                    QuotePoolWithCount(
                        pool = QuotePool(
                            id = "custom_focus",
                            name = "Daily Focus",
                            description = "Personal reminders for deep work",
                            emoji = "\uD83C\uDFAF",
                            isBuiltIn = false,
                        ),
                        quoteCount = 1,
                    ),
                ),
                availablePacks = listOf(
                    QuotePack(
                        id = "motivation",
                        name = "Inspiration & Motivation",
                        description = "Timeless encouragement to take action and keep moving forward",
                        emoji = "\uD83D\uDE80",
                        quotes = listOf(sampleQuote),
                    ),
                ),
                isLoaded = true,
            ),
            searchExpanded = false,
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onTabSelected = {},
            onToggleSearch = {},
            onSearchQueryChanged = {},
            onCategorySelected = {},
            onAddAsReminder = {},
            onUsePackAsRotatingReminder = { _, _, _ -> },
            onCreatePoolClick = {},
            onImportPoolClick = {},
            onDownloadSampleCsvClick = {},
            onCopyPoolToClipboardClick = {},
            onEditPoolClick = {},
            onDeletePoolClick = { _, _ -> },
            onAddQuoteClick = {},
            onBulkPasteClick = {},
            onEditQuoteClick = {},
            onDeleteQuoteClick = {},
            onExportPoolClick = { _, _ -> },
            onInstallPackClick = {},
            onInstallAllPacksClick = {},
            onRemoveBuiltInPackClick = {},
            onDuplicatePackClick = {},
        )
    }
}
