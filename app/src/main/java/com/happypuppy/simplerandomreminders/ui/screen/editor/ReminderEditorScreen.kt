package com.happypuppy.simplerandomreminders.ui.screen.editor

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CollectionsBookmark
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalResources
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.PreviewFontScale
import androidx.compose.ui.tooling.preview.PreviewLightDark
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.core.net.toUri
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference
import com.happypuppy.simplerandomreminders.domain.model.QuotePoolCategory
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.ui.components.ConfirmationDialog
import com.happypuppy.simplerandomreminders.ui.components.YappTopBar
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.ActionItemEditor
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.ColorPickerRow
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.DayOfWeekSelector
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.EmojiIconPicker
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.FrequencySlider
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.NotificationSoundPicker
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.TimeWindowPicker
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing
import com.happypuppy.simplerandomreminders.ui.theme.LocalIsDarkTheme
import com.happypuppy.simplerandomreminders.ui.theme.SimpleRandomRemindersTheme
import com.happypuppy.simplerandomreminders.util.launchSafely
import kotlinx.coroutines.launch
import java.time.DayOfWeek

@Composable
fun ReminderEditorScreen(
    reminderId: Long,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    initialMessage: String = "",
    presetId: String = "",
    initialQuoteCategory: String = "",
    initialEmoji: String = "",
    onManageQuotePools: () -> Unit = {},
    viewModel: ReminderEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val resources = LocalResources.current
    val haptic = LocalHapticFeedback.current
    var showDeleteDialog by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(reminderId, presetId, initialQuoteCategory, initialEmoji) {
        viewModel.loadReminder(
            reminderId = reminderId,
            initialMessage = initialMessage,
            presetId = presetId,
            initialQuoteCategory = initialQuoteCategory,
            initialEmoji = initialEmoji,
        )
    }

    LaunchedEffect(uiState.validationError) {
        val error = uiState.validationError ?: return@LaunchedEffect
        val message = when (error) {
            EditorValidationError.EMPTY_MESSAGE -> resources.getString(R.string.editor_error_empty_message)
            EditorValidationError.INVALID_TIME_WINDOW -> resources.getString(R.string.editor_error_invalid_time_window)
        }
        snackbarHostState.showSnackbar(message)
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                EditorEvent.Saved -> {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onNavigateBack()
                }
                EditorEvent.SaveFailed -> {
                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.editor_error_save_failed),
                    )
                }
                EditorEvent.Deleted -> {
                    haptic.performHapticFeedback(HapticFeedbackType.Confirm)
                    onNavigateBack()
                }
                EditorEvent.DeleteFailed -> {
                    haptic.performHapticFeedback(HapticFeedbackType.Reject)
                    snackbarHostState.showSnackbar(
                        resources.getString(R.string.editor_error_delete_failed),
                    )
                }
            }
        }
    }

    val soundPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = result.data?.let { data ->
                IntentCompat.getParcelableExtra(
                    data,
                    RingtoneManager.EXTRA_RINGTONE_PICKED_URI,
                    android.net.Uri::class.java,
                )
            }
            viewModel.onSoundUriChanged(uri?.toString())
        }
    }

    val currentSoundUri by rememberUpdatedState(uiState.notificationSoundUri)
    val onRequestSoundPicker: () -> Unit = remember(soundPickerLauncher, snackbarHostState, resources, scope) {
        {
            val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                currentSoundUri?.let { uri ->
                    putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, uri.toUri())
                }
            }
            launchSafely(
                launch = { soundPickerLauncher.launch(intent) },
                onUnavailable = {
                    scope.launch {
                        snackbarHostState.showSnackbar(
                            resources.getString(R.string.editor_error_sound_picker_unavailable),
                        )
                    }
                },
            )
        }
    }

    ReminderEditorContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onSave = viewModel::save,
        onMessageChanged = viewModel::onMessageChanged,
        onQuoteCategoryChanged = viewModel::onQuoteCategoryChanged,
        onInstallSelectedPool = {
            uiState.quoteCategory?.let(viewModel::installQuotePack)
        },
        onManageQuotePools = onManageQuotePools,
        onColorChanged = viewModel::onColorChanged,
        onIconEmojiChanged = viewModel::onIconEmojiChanged,
        onFrequencyChanged = viewModel::onFrequencyChanged,
        onStartTimeChanged = viewModel::onStartTimeChanged,
        onEndTimeChanged = viewModel::onEndTimeChanged,
        onDayToggled = viewModel::onDayToggled,
        onDaysSelected = viewModel::onDaysSelected,
        onRequestSoundPicker = onRequestSoundPicker,
        onPreviewNotification = viewModel::previewNotification,
        onActionItemQuestionChanged = viewModel::onActionItemQuestionChanged,
        onRemoveActionItem = viewModel::onRemoveActionItem,
        onAddActionItem = viewModel::onAddActionItem,
        onDeleteRequest = { showDeleteDialog = true },
        modifier = modifier,
    )

    if (showDeleteDialog) {
        ConfirmationDialog(
            title = stringResource(R.string.editor_delete_dialog_title),
            message = stringResource(R.string.editor_delete_dialog_message),
            onConfirm = {
                showDeleteDialog = false
                viewModel.delete()
            },
            onDismiss = { showDeleteDialog = false },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ReminderEditorContent(
    uiState: EditorUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onSave: () -> Unit,
    onMessageChanged: (String) -> Unit,
    onQuoteCategoryChanged: (String?) -> Unit,
    onInstallSelectedPool: () -> Unit,
    onManageQuotePools: () -> Unit,
    onColorChanged: (ReminderColor) -> Unit,
    onIconEmojiChanged: (String) -> Unit,
    onFrequencyChanged: (Int) -> Unit,
    onStartTimeChanged: (Int) -> Unit,
    onEndTimeChanged: (Int) -> Unit,
    onDayToggled: (DayOfWeek) -> Unit,
    onDaysSelected: (Set<DayOfWeek>) -> Unit,
    onRequestSoundPicker: () -> Unit,
    onPreviewNotification: () -> Unit,
    onActionItemQuestionChanged: (Int, String) -> Unit,
    onRemoveActionItem: (Int) -> Unit,
    onAddActionItem: () -> Unit,
    modifier: Modifier = Modifier,
    onDeleteRequest: () -> Unit = {},
) {
    val isDark = LocalIsDarkTheme.current
    val cardBorder = if (isDark) BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant) else null

    Scaffold(
        topBar = {
            YappTopBar(
                title = stringResource(
                    if (uiState.isEditing) R.string.editor_title_edit else R.string.editor_title_new,
                ),
                onNavigateBack = onNavigateBack,
                actions = {
                    if (uiState.isEditing) {
                        IconButton(onClick = onDeleteRequest) {
                            Icon(
                                imageVector = Icons.Default.Delete,
                                contentDescription = stringResource(R.string.cd_delete_reminder),
                            )
                        }
                    }
                },
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onSave,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Icon(
                    imageVector = Icons.Default.Check,
                    contentDescription = stringResource(R.string.action_save),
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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = AppSpacing.maxContentWidth)
                    .imePadding()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = AppSpacing.lg),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
            ) {
                Spacer(modifier = Modifier.height(AppSpacing.xs))

                // Reminder type selector (Custom message vs Rotating quote)
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = cardBorder,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                    ) {
                        Text(
                            text = stringResource(R.string.editor_type_label),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.semantics { heading() },
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                        ) {
                            FilterChip(
                                selected = !uiState.isRotatingQuote,
                                onClick = { onQuoteCategoryChanged(null) },
                                label = { Text(stringResource(R.string.editor_type_custom)) },
                            )
                            FilterChip(
                                selected = uiState.isRotatingQuote,
                                onClick = {
                                    onQuoteCategoryChanged(uiState.quoteCategory ?: QuotePoolCategory.ALL)
                                },
                                label = { Text(stringResource(R.string.editor_type_rotating_quote)) },
                            )
                        }
                        if (uiState.isRotatingQuote) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = AppSpacing.xs),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = stringResource(R.string.editor_quote_category_label),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                TextButton(
                                    onClick = onManageQuotePools,
                                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.CollectionsBookmark,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Spacer(modifier = Modifier.width(AppSpacing.xs))
                                    Text(stringResource(R.string.editor_quote_manage_pools))
                                }
                            }
                            FlowRow(
                                horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
                                verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                            ) {
                                FilterChip(
                                    selected = uiState.quoteCategory == QuotePoolCategory.ALL,
                                    onClick = { onQuoteCategoryChanged(QuotePoolCategory.ALL) },
                                    label = { Text(stringResource(R.string.editor_quote_category_all)) },
                                )
                                uiState.installedPools.forEach { entry ->
                                    FilterChip(
                                        selected = uiState.quoteCategory == entry.pool.id,
                                        onClick = { onQuoteCategoryChanged(entry.pool.id) },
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
                            if (uiState.isSelectedPoolMissing) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(top = AppSpacing.xs),
                                    verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                                ) {
                                    Text(
                                        text = stringResource(R.string.editor_quote_category_missing_warning),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.error,
                                    )
                                    if (uiState.canInstallSelectedPool) {
                                        FilledTonalButton(
                                            onClick = onInstallSelectedPool,
                                            modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Default.Download,
                                                contentDescription = null,
                                            )
                                            Spacer(modifier = Modifier.width(AppSpacing.xs))
                                            Text(stringResource(R.string.editor_quote_install_pack))
                                        }
                                    }
                                }
                            } else if (uiState.installedPools.isEmpty()) {
                                Text(
                                    text = stringResource(R.string.editor_quote_no_pools_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            } else {
                                Text(
                                    text = stringResource(R.string.editor_rotating_quote_hint),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }

                val isMessageError = uiState.validationError == EditorValidationError.EMPTY_MESSAGE
                OutlinedTextField(
                    value = uiState.message,
                    onValueChange = onMessageChanged,
                    modifier = Modifier.fillMaxWidth(),
                    label = {
                        Text(
                            stringResource(
                                if (uiState.isRotatingQuote) R.string.editor_title_label else R.string.editor_message_label,
                            ),
                        )
                    },
                    placeholder = {
                        Text(
                            stringResource(
                                if (uiState.isRotatingQuote) R.string.editor_title_placeholder else R.string.editor_message_placeholder,
                            ),
                        )
                    },
                    supportingText = if (isMessageError) {
                        { Text(stringResource(R.string.editor_error_empty_message)) }
                    } else {
                        null
                    },
                    minLines = if (uiState.isRotatingQuote) 1 else 3,
                    maxLines = if (uiState.isRotatingQuote) 2 else 5,
                    isError = isMessageError,
                )

                ColorPickerRow(
                    selectedColor = uiState.color,
                    onColorSelected = onColorChanged,
                )

                EmojiIconPicker(
                    selectedEmoji = uiState.iconEmoji,
                    selectedColor = uiState.color,
                    isRotatingQuote = uiState.isRotatingQuote,
                    onEmojiChanged = onIconEmojiChanged,
                )

                // Schedule section grouped in a tonal card
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = cardBorder,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.lg),
                    ) {
                        Text(
                            text = stringResource(R.string.editor_schedule_section),
                            style = MaterialTheme.typography.titleSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.semantics { heading() },
                        )

                        FrequencySlider(
                            frequency = uiState.frequencyPerDay,
                            onFrequencyChanged = onFrequencyChanged,
                        )

                        TimeWindowPicker(
                            startMinutes = uiState.timeWindowStartMinutes,
                            endMinutes = uiState.timeWindowEndMinutes,
                            isError = uiState.validationError == EditorValidationError.INVALID_TIME_WINDOW,
                            onStartChanged = onStartTimeChanged,
                            onEndChanged = onEndTimeChanged,
                        )

                        DayOfWeekSelector(
                            selectedDays = uiState.activeDays,
                            onDayToggled = onDayToggled,
                            onDaysSelected = onDaysSelected,
                        )
                    }
                }

                // Sound & preview section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = cardBorder,
                    shape = MaterialTheme.shapes.large,
                ) {
                    Column(
                        modifier = Modifier.padding(AppSpacing.lg),
                        verticalArrangement = Arrangement.spacedBy(AppSpacing.md),
                    ) {
                        NotificationSoundPicker(
                            soundUri = uiState.notificationSoundUri,
                            onRequestSoundPicker = onRequestSoundPicker,
                        )

                        OutlinedButton(
                            onClick = onPreviewNotification,
                            modifier = Modifier
                                .align(Alignment.CenterHorizontally)
                                .defaultMinSize(minHeight = 48.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Notifications,
                                contentDescription = null,
                            )
                            Spacer(modifier = Modifier.width(AppSpacing.sm))
                            Text(stringResource(R.string.editor_preview_notification))
                        }
                    }
                }

                // Action items section
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    border = cardBorder,
                    shape = MaterialTheme.shapes.large,
                ) {
                    ActionItemEditor(
                        actionItems = uiState.actionItems,
                        onQuestionChanged = onActionItemQuestionChanged,
                        onRemoveItem = onRemoveActionItem,
                        onAddItem = onAddActionItem,
                        modifier = Modifier.padding(AppSpacing.lg),
                    )
                }

                Spacer(
                    modifier = Modifier
                        .height(88.dp)
                        .navigationBarsPadding(),
                )
            }
        }
    }
}

@PreviewLightDark
@PreviewFontScale
@Composable
private fun ReminderEditorPreview() {
    SimpleRandomRemindersTheme(darkModePreference = DarkModePreference.SYSTEM, dynamicColor = false) {
        ReminderEditorContent(
            uiState = EditorUiState(
                message = "Take a 2-minute stretch break",
                color = ReminderColor.TEAL,
                frequencyPerDay = 4,
                isEditing = false,
                isLoaded = true,
            ),
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onSave = {},
            onMessageChanged = {},
            onQuoteCategoryChanged = {},
            onInstallSelectedPool = {},
            onManageQuotePools = {},
            onColorChanged = {},
            onIconEmojiChanged = {},
            onFrequencyChanged = {},
            onStartTimeChanged = {},
            onEndTimeChanged = {},
            onDayToggled = {},
            onDaysSelected = {},
            onRequestSoundPicker = {},
            onPreviewNotification = {},
            onActionItemQuestionChanged = { _, _ -> },
            onRemoveActionItem = {},
            onAddActionItem = {},
        )
    }
}
