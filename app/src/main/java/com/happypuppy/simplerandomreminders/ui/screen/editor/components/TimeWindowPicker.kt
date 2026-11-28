package com.happypuppy.simplerandomreminders.ui.screen.editor.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing
import com.happypuppy.simplerandomreminders.ui.theme.tabular
import com.happypuppy.simplerandomreminders.util.formatMinutes

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimeWindowPicker(
    startMinutes: Int,
    endMinutes: Int,
    onStartChanged: (Int) -> Unit,
    onEndChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    isError: Boolean = false,
) {
    var showStartPicker by rememberSaveable { mutableStateOf(false) }
    var showEndPicker by rememberSaveable { mutableStateOf(false) }

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.editor_time_window_label),
            style = MaterialTheme.typography.labelLarge,
            color = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(AppSpacing.sm))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.md),
        ) {
            TimeChip(
                label = stringResource(R.string.editor_time_from),
                minutes = startMinutes,
                isError = isError,
                onClick = { showStartPicker = true },
                modifier = Modifier.weight(1f),
            )
            TimeChip(
                label = stringResource(R.string.editor_time_to),
                minutes = endMinutes,
                isError = isError,
                onClick = { showEndPicker = true },
                modifier = Modifier.weight(1f),
            )
        }
        if (isError) {
            Spacer(modifier = Modifier.height(AppSpacing.xs))
            Text(
                text = stringResource(R.string.editor_error_invalid_time_window),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.error,
            )
        }
    }

    if (showStartPicker) {
        TimePickerDialog(
            title = stringResource(R.string.editor_time_picker_start_title),
            initialMinutes = startMinutes,
            onConfirm = { minutes ->
                onStartChanged(minutes)
                showStartPicker = false
            },
            onDismiss = { showStartPicker = false },
        )
    }

    if (showEndPicker) {
        TimePickerDialog(
            title = stringResource(R.string.editor_time_picker_end_title),
            initialMinutes = endMinutes,
            onConfirm = { minutes ->
                onEndChanged(minutes)
                showEndPicker = false
            },
            onDismiss = { showEndPicker = false },
        )
    }
}

@Composable
private fun TimeChip(
    label: String,
    minutes: Int,
    isError: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale
    val borderColor = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.outline
    OutlinedCard(
        modifier = modifier
            .defaultMinSize(minHeight = 56.dp)
            .clip(MaterialTheme.shapes.medium)
            .clickable(onClick = onClick),
        shape = MaterialTheme.shapes.medium,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Column(modifier = Modifier.padding(AppSpacing.md)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = formatMinutes(minutes, locale),
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun TimePickerDialog(
    title: String,
    initialMinutes: Int,
    onConfirm: (Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val state = rememberTimePickerState(
        initialHour = initialMinutes / 60,
        initialMinute = initialMinutes % 60,
    )
    val windowHeightDp = with(LocalDensity.current) {
        LocalWindowInfo.current.containerSize.height.toDp()
    }
    val useCompactInput = windowHeightDp < 480.dp

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        title = { Text(title) },
        confirmButton = {
            TextButton(onClick = { onConfirm(state.hour * 60 + state.minute) }) {
                Text(stringResource(R.string.action_ok))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.action_cancel))
            }
        },
        text = {
            if (useCompactInput) {
                TimeInput(state = state)
            } else {
                TimePicker(state = state)
            }
        },
    )
}
