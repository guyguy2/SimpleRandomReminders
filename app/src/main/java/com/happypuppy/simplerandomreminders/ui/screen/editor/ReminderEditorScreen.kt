package com.happypuppy.simplerandomreminders.ui.screen.editor

import android.app.Activity
import android.content.Intent
import android.media.RingtoneManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.IntentCompat
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.happypuppy.simplerandomreminders.ui.components.YappTopBar
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.ActionItemEditor
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.ColorPickerRow
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.DayOfWeekSelector
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.FrequencySlider
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.NotificationSoundPicker
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.TimeWindowPicker

@Composable
fun ReminderEditorScreen(
    reminderId: Long,
    initialMessage: String = "",
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    viewModel: ReminderEditorViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(reminderId) {
        viewModel.loadReminder(reminderId, initialMessage)
    }

    LaunchedEffect(uiState.validationError) {
        uiState.validationError?.let {
            snackbarHostState.showSnackbar(it)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                EditorEvent.Saved -> onNavigateBack()
            }
        }
    }

    val soundPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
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

    Scaffold(
        topBar = {
            YappTopBar(
                title = if (uiState.isEditing) "Edit Reminder" else "New Reminder",
                onNavigateBack = onNavigateBack,
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = viewModel::save,
                containerColor = MaterialTheme.colorScheme.primary,
            ) {
                Icon(Icons.Default.Check, contentDescription = "Save")
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
        modifier = modifier,
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 16.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = uiState.message,
                onValueChange = viewModel::onMessageChanged,
                modifier = Modifier.fillMaxWidth(),
                label = { Text("Reminder message") },
                placeholder = { Text("What do you want to be reminded of?") },
                minLines = 3,
                maxLines = 5,
                isError = uiState.validationError != null,
            )

            ColorPickerRow(
                selectedColor = uiState.color,
                onColorSelected = viewModel::onColorChanged,
            )

            // Schedule section grouped in a card
            OutlinedCard(
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Schedule",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )

                    FrequencySlider(
                        frequency = uiState.frequencyPerDay,
                        onFrequencyChanged = viewModel::onFrequencyChanged,
                    )

                    TimeWindowPicker(
                        startMinutes = uiState.timeWindowStartMinutes,
                        endMinutes = uiState.timeWindowEndMinutes,
                        onStartChanged = viewModel::onStartTimeChanged,
                        onEndChanged = viewModel::onEndTimeChanged,
                    )

                    DayOfWeekSelector(
                        selectedDays = uiState.activeDays,
                        onDayToggled = viewModel::onDayToggled,
                        onDaysSelected = viewModel::onDaysSelected,
                    )
                }
            }

            HorizontalDivider()

            NotificationSoundPicker(
                soundUri = uiState.notificationSoundUri,
                onSoundSelected = viewModel::onSoundUriChanged,
                onRequestSoundPicker = {
                    val intent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                        putExtra(RingtoneManager.EXTRA_RINGTONE_TYPE, RingtoneManager.TYPE_NOTIFICATION)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                        putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, true)
                        uiState.notificationSoundUri?.let { uri ->
                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, android.net.Uri.parse(uri))
                        }
                    }
                    soundPickerLauncher.launch(intent)
                },
            )

            OutlinedButton(
                onClick = viewModel::previewNotification,
                modifier = Modifier.align(Alignment.CenterHorizontally),
            ) {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = null,
                    modifier = Modifier.padding(end = 8.dp),
                )
                Text("Preview notification")
            }

            HorizontalDivider()

            ActionItemEditor(
                actionItems = uiState.actionItems,
                onQuestionChanged = viewModel::onActionItemQuestionChanged,
                onRemoveItem = viewModel::onRemoveActionItem,
                onAddItem = viewModel::onAddActionItem,
            )

            // Enough space to scroll past FAB
            Spacer(
                modifier = Modifier
                    .height(88.dp)
                    .navigationBarsPadding(),
            )
        }
    }
}
