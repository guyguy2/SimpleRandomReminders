package com.happypuppy.simplerandomreminders.ui.screen.home

import android.app.AlarmManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.provider.Settings
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SearchOff
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.domain.model.Reminder
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.domain.model.SortMode
import com.happypuppy.simplerandomreminders.ui.components.LARGE_FONT_SCALE_THRESHOLD
import com.happypuppy.simplerandomreminders.ui.components.YappTopBar
import com.happypuppy.simplerandomreminders.ui.screen.home.components.EmptyStateView
import com.happypuppy.simplerandomreminders.ui.screen.home.components.PresetsBottomSheet
import com.happypuppy.simplerandomreminders.ui.screen.home.components.ReminderCard
import com.happypuppy.simplerandomreminders.ui.screen.home.components.SortChipRow
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing
import com.happypuppy.simplerandomreminders.ui.theme.LocalIsDarkTheme
import com.happypuppy.simplerandomreminders.ui.theme.LocalReducedMotion
import com.happypuppy.simplerandomreminders.ui.theme.SimpleRandomRemindersTheme
import kotlinx.coroutines.launch

@Composable
fun HomeScreen(
    onCreateReminder: () -> Unit,
    onEditReminder: (Long) -> Unit,
    onCustomizePreset: (String) -> Unit,
    onNavigateToSettings: () -> Unit,
    onNavigateToQuotes: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: HomeViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    var searchExpanded by rememberSaveable { mutableStateOf(false) }
    var showPresetsSheet by rememberSaveable { mutableStateOf(false) }
    var canScheduleExactAlarms by remember {
        mutableStateOf(
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: true,
        )
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is HomeEvent.PresetAdded -> {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.home_preset_added, event.title),
                    )
                }
            }
        }
    }

    LifecycleResumeEffect(context) {
        val grantedNow =
            context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() ?: true
        if (!canScheduleExactAlarms && grantedNow) {
            viewModel.onExactAlarmPermissionGranted()
        }
        canScheduleExactAlarms = grantedNow
        onPauseOrDispose {}
    }

    val deletedMessage = stringResource(R.string.home_reminder_deleted)
    val undoLabel = stringResource(R.string.action_undo)

    HomeScreenContent(
        uiState = uiState,
        searchExpanded = searchExpanded,
        showExactAlarmBanner = !canScheduleExactAlarms,
        snackbarHostState = snackbarHostState,
        onToggleSearch = {
            if (searchExpanded) {
                searchExpanded = false
                viewModel.onSearchQueryChanged("")
            } else {
                searchExpanded = true
            }
        },
        onSearchQueryChanged = viewModel::onSearchQueryChanged,
        onSortModeChanged = viewModel::onSortModeChanged,
        onCreateReminder = onCreateReminder,
        onEditReminder = onEditReminder,
        onToggleReminder = viewModel::onToggleReminder,
        onDeleteReminder = { reminder ->
            val deletedSnapshot = reminder
            viewModel.onDeleteReminder(deletedSnapshot)
            scope.launch {
                val result = snackbarHostState.showSnackbar(
                    message = deletedMessage,
                    actionLabel = undoLabel,
                    duration = SnackbarDuration.Short,
                )
                if (result == SnackbarResult.ActionPerformed) {
                    viewModel.onUndoDeleteReminder(deletedSnapshot)
                }
            }
        },
        onRequestExactAlarmPermission = {
            try {
                context.startActivity(Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM))
            } catch (_: ActivityNotFoundException) {
                // Fallback safely on devices without the exact-alarm settings screen.
            }
        },
        onOpenPresets = { showPresetsSheet = true },
        onNavigateToQuotes = onNavigateToQuotes,
        onNavigateToSettings = onNavigateToSettings,
        modifier = modifier,
    )

    if (showPresetsSheet) {
        PresetsBottomSheet(
            onDismiss = { showPresetsSheet = false },
            onAddPreset = { preset ->
                viewModel.onAddPreset(preset)
                showPresetsSheet = false
            },
            onCustomizePreset = { preset ->
                showPresetsSheet = false
                onCustomizePreset(preset.id)
            },
        )
    }
}

@Composable
internal fun HomeScreenContent(
    uiState: HomeUiState,
    searchExpanded: Boolean,
    showExactAlarmBanner: Boolean,
    snackbarHostState: SnackbarHostState,
    onToggleSearch: () -> Unit,
    onSearchQueryChanged: (String) -> Unit,
    onSortModeChanged: (SortMode) -> Unit,
    onCreateReminder: () -> Unit,
    onEditReminder: (Long) -> Unit,
    onToggleReminder: (Reminder) -> Unit,
    onDeleteReminder: (Reminder) -> Unit,
    onRequestExactAlarmPermission: () -> Unit,
    onOpenPresets: () -> Unit,
    onNavigateToQuotes: () -> Unit,
    onNavigateToSettings: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current

    Scaffold(
        topBar = {
            YappTopBar(
                title = stringResource(R.string.home_title),
                actions = {
                    IconButton(onClick = onToggleSearch) {
                        Icon(
                            imageVector = if (searchExpanded) Icons.Default.Close else Icons.Default.Search,
                            contentDescription = stringResource(
                                if (searchExpanded) R.string.cd_close_search else R.string.cd_search,
                            ),
                        )
                    }
                    IconButton(onClick = onOpenPresets) {
                        Icon(
                            imageVector = Icons.Default.AutoAwesome,
                            contentDescription = stringResource(R.string.cd_presets),
                        )
                    }
                    IconButton(onClick = onNavigateToQuotes) {
                        Icon(
                            imageVector = Icons.Default.FormatQuote,
                            contentDescription = stringResource(R.string.cd_quotes),
                        )
                    }
                    IconButton(onClick = onNavigateToSettings) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = stringResource(R.string.cd_settings),
                        )
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateReminder,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = stringResource(R.string.cd_add_reminder),
                )
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter,
        ) {
            if (uiState.reminders.isEmpty() && !uiState.isLoading && uiState.searchQuery.isBlank() && !searchExpanded) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = AppSpacing.maxContentWidth),
                ) {
                    if (showExactAlarmBanner) {
                        ExactAlarmBanner(
                            onRequestPermission = onRequestExactAlarmPermission,
                            modifier = Modifier.padding(horizontal = AppSpacing.lg, vertical = AppSpacing.sm),
                        )
                    }
                    EmptyStateView(
                        onCreateReminder = onCreateReminder,
                        onOpenPresets = onOpenPresets,
                        modifier = Modifier.weight(1f),
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = AppSpacing.maxContentWidth),
                    contentPadding = PaddingValues(
                        start = AppSpacing.lg,
                        top = AppSpacing.sm,
                        end = AppSpacing.lg,
                        bottom = 88.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                ) {
                    if (showExactAlarmBanner) {
                        item(key = "exact-alarm-banner") {
                            ExactAlarmBanner(onRequestPermission = onRequestExactAlarmPermission)
                        }
                    }

                    if (searchExpanded) {
                        item(key = "search-field") {
                            OutlinedTextField(
                                value = uiState.searchQuery,
                                onValueChange = onSearchQueryChanged,
                                modifier = Modifier.fillMaxWidth(),
                                placeholder = { Text(stringResource(R.string.home_search_placeholder)) },
                                leadingIcon = {
                                    Icon(Icons.Default.Search, contentDescription = null)
                                },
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

                    item(key = "sort-chips") {
                        SortChipRow(
                            currentSort = uiState.sortMode,
                            onSortSelected = onSortModeChanged,
                        )
                    }

                    if (uiState.reminders.isEmpty() && !uiState.isLoading) {
                        item(key = "search-empty") {
                            SearchEmptyState(
                                onClearSearch = { onSearchQueryChanged("") },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = AppSpacing.xxl),
                            )
                        }
                    } else {
                        items(
                            items = uiState.reminders,
                            key = { it.id },
                        ) { reminder ->
                            SwipeToDeleteReminderCard(
                                reminder = reminder,
                                onToggle = { onToggleReminder(reminder) },
                                onClick = { onEditReminder(reminder.id) },
                                onDelete = { onDeleteReminder(reminder) },
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ExactAlarmBanner(
    onRequestPermission: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isDark = LocalIsDarkTheme.current
    val isLargeFont = LocalDensity.current.fontScale >= LARGE_FONT_SCALE_THRESHOLD
    Card(
        modifier = modifier.fillMaxWidth(),
        shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        ),
        border = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null,
    ) {
        if (isLargeFont) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        imageVector = Icons.Default.Alarm,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(24.dp),
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.md))
                    Text(
                        text = stringResource(R.string.home_exact_alarm_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f),
                    )
                }
                Text(
                    text = stringResource(R.string.home_exact_alarm_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FilledTonalButton(
                    onClick = onRequestPermission,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.home_exact_alarm_cta))
                }
            }
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(AppSpacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Icon(
                    imageVector = Icons.Default.Alarm,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(24.dp),
                )
                Spacer(modifier = Modifier.width(AppSpacing.md))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.home_exact_alarm_title),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.height(AppSpacing.xs))
                    Text(
                        text = stringResource(R.string.home_exact_alarm_body),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Spacer(modifier = Modifier.width(AppSpacing.sm))
                FilledTonalButton(onClick = onRequestPermission) {
                    Text(stringResource(R.string.home_exact_alarm_cta))
                }
            }
        }
    }
}

@Composable
private fun SearchEmptyState(
    onClearSearch: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(horizontal = AppSpacing.xl),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(
            imageVector = Icons.Default.SearchOff,
            contentDescription = null,
            modifier = Modifier.size(48.dp),
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(AppSpacing.md))
        Text(
            text = stringResource(R.string.home_search_empty_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(AppSpacing.xs))
        Text(
            text = stringResource(R.string.home_search_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(AppSpacing.lg))
        OutlinedButton(onClick = onClearSearch) {
            Icon(
                imageVector = Icons.Default.Close,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(AppSpacing.xs))
            Text(stringResource(R.string.action_clear_search))
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SwipeToDeleteReminderCard(
    reminder: Reminder,
    onToggle: () -> Unit,
    onClick: () -> Unit,
    onDelete: () -> Unit,
) {
    val dismissState = rememberSwipeToDismissBoxState()
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val deleteActionLabel = stringResource(R.string.action_delete)
    var hasFiredDelete by remember(reminder.id) { mutableStateOf(false) }
    var hasFiredThresholdHaptic by remember(reminder.id) { mutableStateOf(false) }

    LaunchedEffect(dismissState.targetValue) {
        if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart && !hasFiredThresholdHaptic) {
            hasFiredThresholdHaptic = true
            haptic.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
        } else if (dismissState.targetValue == SwipeToDismissBoxValue.Settled) {
            hasFiredThresholdHaptic = false
        }
    }

    LaunchedEffect(dismissState.currentValue) {
        if (dismissState.currentValue == SwipeToDismissBoxValue.EndToStart && !hasFiredDelete) {
            hasFiredDelete = true
            onDelete()
        }
    }

    SwipeToDismissBox(
        state = dismissState,
        enableDismissFromStartToEnd = false,
        backgroundContent = {
            val targetColor = if (dismissState.targetValue == SwipeToDismissBoxValue.EndToStart) {
                MaterialTheme.colorScheme.error
            } else {
                Color.Transparent
            }
            val color by animateColorAsState(
                targetValue = targetColor,
                animationSpec = if (reducedMotion) snap() else spring(),
                label = "swipe-bg",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(color, MaterialTheme.shapes.medium)
                    .padding(horizontal = 20.dp),
                contentAlignment = Alignment.CenterEnd,
            ) {
                Icon(
                    imageVector = Icons.Default.Delete,
                    contentDescription = stringResource(R.string.action_delete),
                    tint = MaterialTheme.colorScheme.onError,
                )
            }
        },
    ) {
        ReminderCard(
            reminder = reminder,
            onToggle = onToggle,
            onClick = onClick,
            modifier = Modifier.semantics {
                customActions = listOf(
                    CustomAccessibilityAction(deleteActionLabel) {
                        onDelete()
                        true
                    },
                )
            },
        )
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun HomeScreenPopulatedPreview() {
    SimpleRandomRemindersTheme(darkModePreference = DarkModePreference.SYSTEM, dynamicColor = false) {
        HomeScreenContent(
            uiState = HomeUiState(
                reminders = listOf(
                    Reminder(
                        id = 1,
                        message = "Drink a full glass of water and check posture",
                        color = ReminderColor.TEAL,
                        frequencyPerDay = 4,
                        isActive = true,
                    ),
                    Reminder(
                        id = 2,
                        message = "Take three slow deep breaths",
                        color = ReminderColor.ORANGE,
                        frequencyPerDay = 2,
                        isActive = false,
                    ),
                ),
                isLoading = false,
            ),
            searchExpanded = false,
            showExactAlarmBanner = false,
            snackbarHostState = remember { SnackbarHostState() },
            onToggleSearch = {},
            onSearchQueryChanged = {},
            onSortModeChanged = {},
            onCreateReminder = {},
            onEditReminder = {},
            onToggleReminder = {},
            onDeleteReminder = {},
            onRequestExactAlarmPermission = {},
            onOpenPresets = {},
            onNavigateToQuotes = {},
            onNavigateToSettings = {},
        )
    }
}

@PreviewLightDark
@Composable
private fun HomeScreenEmptyPreview() {
    SimpleRandomRemindersTheme(darkModePreference = DarkModePreference.SYSTEM, dynamicColor = false) {
        HomeScreenContent(
            uiState = HomeUiState(reminders = emptyList(), isLoading = false),
            searchExpanded = false,
            showExactAlarmBanner = false,
            snackbarHostState = remember { SnackbarHostState() },
            onToggleSearch = {},
            onSearchQueryChanged = {},
            onSortModeChanged = {},
            onCreateReminder = {},
            onEditReminder = {},
            onToggleReminder = {},
            onDeleteReminder = {},
            onRequestExactAlarmPermission = {},
            onOpenPresets = {},
            onNavigateToQuotes = {},
            onNavigateToSettings = {},
        )
    }
}
