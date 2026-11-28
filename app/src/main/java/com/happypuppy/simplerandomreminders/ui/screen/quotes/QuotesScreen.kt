package com.happypuppy.simplerandomreminders.ui.screen.quotes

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
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePack
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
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
    var searchExpanded by rememberSaveable { mutableStateOf(false) }

    QuotesScreenContent(
        uiState = uiState,
        searchExpanded = searchExpanded,
        onNavigateBack = onNavigateBack,
        onToggleSearch = {
            if (searchExpanded) {
                searchExpanded = false
                viewModel.onSearchQueryChanged("")
            } else {
                searchExpanded = true
            }
        },
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onCategorySelected = viewModel::onCategorySelected,
        onAddAsReminder = onAddAsReminder,
        onUsePackAsRotatingReminder = onUsePackAsRotatingReminder,
        modifier = modifier,
    )
}

@Composable
internal fun QuotesScreenContent(
    uiState: QuotesUiState,
    searchExpanded: Boolean,
    onNavigateBack: () -> Unit,
    onToggleSearch: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onCategorySelected: (String?) -> Unit,
    onAddAsReminder: (String) -> Unit,
    onUsePackAsRotatingReminder: (categoryId: String, title: String, emoji: String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val isDark = LocalIsDarkTheme.current

    Scaffold(
        topBar = {
            YappTopBar(
                title = stringResource(R.string.quotes_title),
                onNavigateBack = onNavigateBack,
                actions = {
                    IconButton(onClick = onToggleSearch) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(
                                if (searchExpanded) R.string.cd_close_search else R.string.cd_search,
                            ),
                        )
                    }
                },
            )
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
                    bottom = AppSpacing.xxl,
                ),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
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
                        if (uiState.packs.isNotEmpty()) {
                            uiState.packs.forEach { pack ->
                                FilterChip(
                                    selected = uiState.selectedCategory == pack.id,
                                    onClick = { onCategorySelected(pack.id) },
                                    leadingIcon = {
                                        Text(
                                            text = pack.emoji,
                                            style = MaterialTheme.typography.labelLarge,
                                            modifier = Modifier.clearAndSetSemantics {},
                                        )
                                    },
                                    label = { Text(pack.name) },
                                )
                            }
                        } else {
                            uiState.categories.forEach { category ->
                                FilterChip(
                                    selected = uiState.selectedCategory == category,
                                    onClick = { onCategorySelected(category) },
                                    label = { Text(category.replaceFirstChar { it.uppercase() }) },
                                )
                            }
                        }
                    }
                }

                if (uiState.searchQuery.isBlank() && (uiState.packs.isNotEmpty() || uiState.quotes.isNotEmpty())) {
                    item(key = "quotes-pack-banner") {
                        val selectedPack = uiState.selectedPack
                        val allPacksTitle = stringResource(R.string.quotes_all_packs_title)
                        val allPacksDescription = stringResource(R.string.quotes_all_packs_description)
                        val bannerTitle = selectedPack?.name ?: allPacksTitle
                        val bannerDescription = selectedPack?.description ?: allPacksDescription
                        val bannerEmoji = selectedPack?.emoji ?: "\u2728"
                        val bannerCount = selectedPack?.quotes?.size ?: uiState.quotes.size
                        val categoryId = selectedPack?.id ?: QuotePoolCategory.ALL

                        QuotePackBanner(
                            emoji = bannerEmoji,
                            title = bannerTitle,
                            description = bannerDescription,
                            quoteCount = bannerCount,
                            isDark = isDark,
                            onUseAsRotatingReminder = {
                                onUsePackAsRotatingReminder(
                                    categoryId,
                                    if (selectedPack != null) selectedPack.name else "",
                                    bannerEmoji,
                                )
                            },
                        )
                    }
                }

                if (uiState.quotes.isEmpty() && uiState.searchQuery.isNotBlank()) {
                    item(key = "quotes-empty") {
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
                            OutlinedButton(onClick = { onSearchQueryChanged("") }) {
                                Text(stringResource(R.string.action_clear_search))
                            }
                        }
                    }
                } else {
                    items(items = uiState.quotes, key = { it.id }) { quote ->
                        Card(
                            modifier = Modifier.fillMaxWidth(),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                            ),
                            border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            Column(
                                modifier = Modifier.padding(AppSpacing.lg),
                            ) {
                                Text(
                                    text = stringResource(R.string.quotes_text_format, quote.text),
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    fontStyle = FontStyle.Italic,
                                )
                                Text(
                                    text = stringResource(R.string.quotes_author_format, quote.author),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = AppSpacing.xs),
                                )
                                TextButton(
                                    onClick = { onAddAsReminder(quote.text) },
                                    modifier = Modifier
                                        .padding(top = AppSpacing.xs)
                                        .defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null)
                                    Spacer(modifier = Modifier.width(AppSpacing.xs))
                                    Text(stringResource(R.string.quotes_add_as_reminder))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuotePackBanner(
    emoji: String,
    title: String,
    description: String,
    quoteCount: Int,
    isDark: Boolean,
    onUseAsRotatingReminder: () -> Unit,
    modifier: Modifier = Modifier,
) {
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
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                        text = description,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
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

@PreviewLightDark
@Composable
private fun QuotesScreenPreview() {
    val sampleQuote = Quote(
        id = 1,
        text = "Small daily improvements over time lead to stunning results.",
        author = "Robin Sharma",
        category = "motivation",
    )
    SimpleRandomRemindersTheme(darkModePreference = DarkModePreference.SYSTEM, dynamicColor = false) {
        QuotesScreenContent(
            uiState = QuotesUiState(
                quotes = listOf(sampleQuote),
                categories = listOf("motivation", "mindfulness", "health"),
                packs = listOf(
                    QuotePack(
                        id = "motivation",
                        name = "Inspiration & Motivation",
                        description = "Timeless encouragement to take action and keep moving forward",
                        emoji = "\uD83D\uDE80",
                        quotes = listOf(sampleQuote),
                    ),
                ),
            ),
            searchExpanded = false,
            onNavigateBack = {},
            onToggleSearch = {},
            onSearchQueryChanged = {},
            onCategorySelected = {},
            onAddAsReminder = {},
            onUsePackAsRotatingReminder = { _, _, _ -> },
        )
    }
}
