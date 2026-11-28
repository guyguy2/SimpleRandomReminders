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
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.res.stringResource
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
import com.happypuppy.simplerandomreminders.ui.components.YappTopBar
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing
import com.happypuppy.simplerandomreminders.ui.theme.LocalIsDarkTheme
import com.happypuppy.simplerandomreminders.ui.theme.SimpleRandomRemindersTheme

@Composable
fun QuotesScreen(
    onNavigateBack: () -> Unit,
    onAddAsReminder: (String) -> Unit,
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
                        uiState.categories.forEach { category ->
                            FilterChip(
                                selected = uiState.selectedCategory == category,
                                onClick = { onCategorySelected(category) },
                                label = { Text(category.replaceFirstChar { it.uppercase() }) },
                            )
                        }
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

@PreviewLightDark
@Composable
private fun QuotesScreenPreview() {
    SimpleRandomRemindersTheme(darkModePreference = DarkModePreference.SYSTEM, dynamicColor = false) {
        QuotesScreenContent(
            uiState = QuotesUiState(
                quotes = listOf(
                    Quote(
                        id = 1,
                        text = "Small daily improvements over time lead to stunning results.",
                        author = "Robin Sharma",
                        category = "motivation",
                    ),
                ),
                categories = listOf("motivation", "mindfulness", "health"),
            ),
            searchExpanded = false,
            onNavigateBack = {},
            onToggleSearch = {},
            onSearchQueryChanged = {},
            onCategorySelected = {},
            onAddAsReminder = {},
        )
    }
}
