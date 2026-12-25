package com.happypuppy.simplerandomreminders.ui.screen.quotes

import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.Quote
import com.happypuppy.simplerandomreminders.domain.model.QuotePool
import com.happypuppy.simplerandomreminders.domain.quotes.QuoteImportExport
import com.happypuppy.simplerandomreminders.ui.screen.editor.components.EmojiSuggestion
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing

private val QuickPoolEmojis: List<EmojiSuggestion> = listOf(
    EmojiSuggestion("\u2728", R.string.emoji_label_inspiration),
    EmojiSuggestion("\uD83D\uDCAC", R.string.emoji_label_speech_balloon),
    EmojiSuggestion("\uD83C\uDF1F", R.string.emoji_label_glowing_star),
    EmojiSuggestion("\uD83E\uDDE0", R.string.emoji_label_brain),
    EmojiSuggestion("\u2764\uFE0F", R.string.emoji_label_self_care),
    EmojiSuggestion("\uD83C\uDFAF", R.string.emoji_label_habits),
    EmojiSuggestion("\uD83C\uDF3F", R.string.emoji_label_mindfulness),
    EmojiSuggestion("\uD83D\uDD25", R.string.emoji_label_fire),
    EmojiSuggestion("\uD83D\uDCD6", R.string.emoji_label_open_book),
    EmojiSuggestion("\uD83C\uDF05", R.string.emoji_label_sunrise),
    EmojiSuggestion("\uD83D\uDCAA", R.string.emoji_label_workout),
    EmojiSuggestion("\uD83C\uDFDB\uFE0F", R.string.emoji_label_stoic),
)

@Composable
internal fun CreateEditPoolDialog(
    initialPool: QuotePool?,
    onDismiss: () -> Unit,
    onConfirm: (name: String, emoji: String, description: String) -> Unit,
) {
    var name by rememberSaveable(initialPool?.id) { mutableStateOf(initialPool?.name.orEmpty()) }
    var description by rememberSaveable(initialPool?.id) { mutableStateOf(initialPool?.description.orEmpty()) }
    var emoji by rememberSaveable(initialPool?.id) {
        mutableStateOf(initialPool?.emoji ?: QuickPoolEmojis.first().emoji)
    }
    var showError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initialPool == null) {
                        R.string.quotes_dialog_create_pool_title
                    } else {
                        R.string.quotes_dialog_edit_pool_title
                    },
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = {
                        name = it
                        showError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.quotes_dialog_pool_name)) },
                    placeholder = { Text(stringResource(R.string.quotes_dialog_pool_name_placeholder)) },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(stringResource(R.string.quotes_dialog_pool_name_error)) }
                    } else {
                        null
                    },
                    singleLine = true,
                )
                OutlinedTextField(
                    value = description,
                    onValueChange = { description = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.quotes_dialog_pool_description)) },
                    placeholder = { Text(stringResource(R.string.quotes_dialog_pool_description_placeholder)) },
                    maxLines = 2,
                )
                Text(
                    text = stringResource(R.string.quotes_dialog_pool_emoji),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
                ) {
                    QuickPoolEmojis.forEach { candidate ->
                        val label = stringResource(candidate.labelRes)
                        FilterChip(
                            selected = emoji == candidate.emoji,
                            onClick = { emoji = candidate.emoji },
                            modifier = Modifier.semantics { contentDescription = label },
                            label = {
                                Text(
                                    text = candidate.emoji,
                                    modifier = Modifier.clearAndSetSemantics {},
                                )
                            },
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = name.trim()
                    if (trimmed.isEmpty()) {
                        showError = true
                    } else {
                        onConfirm(trimmed, emoji, description.trim())
                    }
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(
                    stringResource(
                        if (initialPool == null) R.string.quotes_action_create else R.string.quotes_action_save,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.quotes_action_cancel))
            }
        },
    )
}

@Composable
internal fun AddEditQuoteDialog(
    initialQuote: Quote?,
    onDismiss: () -> Unit,
    onConfirm: (text: String, author: String) -> Unit,
) {
    var text by rememberSaveable(initialQuote?.id) { mutableStateOf(initialQuote?.text.orEmpty()) }
    var author by rememberSaveable(initialQuote?.id) { mutableStateOf(initialQuote?.author.orEmpty()) }
    var showError by rememberSaveable { mutableStateOf(false) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                stringResource(
                    if (initialQuote == null) {
                        R.string.quotes_dialog_add_quote_title
                    } else {
                        R.string.quotes_dialog_edit_quote_title
                    },
                ),
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                OutlinedTextField(
                    value = text,
                    onValueChange = {
                        text = it
                        showError = false
                    },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.quotes_dialog_quote_text)) },
                    isError = showError,
                    supportingText = if (showError) {
                        { Text(stringResource(R.string.quotes_dialog_quote_text_error)) }
                    } else {
                        null
                    },
                    minLines = 3,
                    maxLines = 6,
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text(stringResource(R.string.quotes_dialog_quote_author)) },
                    singleLine = true,
                )
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val trimmed = text.trim()
                    if (trimmed.isEmpty()) {
                        showError = true
                    } else {
                        onConfirm(trimmed, author.trim())
                    }
                },
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(
                    stringResource(
                        if (initialQuote == null) R.string.quotes_action_add else R.string.quotes_action_save,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.quotes_action_cancel))
            }
        },
    )
}

@Composable
internal fun BulkPasteQuotesDialog(
    poolId: String,
    onReadClipboard: () -> String?,
    onClipboardEmpty: () -> Unit,
    onDismiss: () -> Unit,
    onConfirm: (rawText: String) -> Unit,
) {
    var rawText by rememberSaveable { mutableStateOf("") }
    val parsedCount = remember(rawText, poolId) {
        QuoteImportExport.parseBulkText(rawText, poolId).size
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.quotes_dialog_bulk_title)) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.quotes_dialog_bulk_hint),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = {
                        val pasted = onReadClipboard()?.trim().orEmpty()
                        if (pasted.isEmpty()) {
                            onClipboardEmpty()
                        } else {
                            rawText = if (rawText.isBlank()) pasted else "$rawText\n$pasted"
                        }
                    },
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.xs))
                    Text(stringResource(R.string.quotes_paste_clipboard))
                }
                OutlinedTextField(
                    value = rawText,
                    onValueChange = { rawText = it },
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 160.dp, max = 280.dp),
                    placeholder = { Text(stringResource(R.string.quotes_dialog_bulk_placeholder)) },
                    minLines = 6,
                )
                if (parsedCount > 0) {
                    Text(
                        text = pluralStringResource(R.plurals.quotes_dialog_bulk_count, parsedCount, parsedCount),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = { onConfirm(rawText) },
                enabled = parsedCount > 0,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.quotes_action_add))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.quotes_action_cancel))
            }
        },
    )
}

@Composable
internal fun ImportPoolDialog(
    targetPoolName: String?,
    onDownloadSampleCsv: () -> Unit,
    onDismiss: () -> Unit,
    onChooseFile: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                if (targetPoolName != null) {
                    stringResource(R.string.quotes_dialog_import_into_title, targetPoolName)
                } else {
                    stringResource(R.string.quotes_dialog_import_title)
                },
            )
        },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            ) {
                Text(
                    text = stringResource(R.string.quotes_dialog_import_intro),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                ImportFormatRow(
                    badge = stringResource(R.string.quotes_dialog_import_json_label),
                    description = stringResource(R.string.quotes_dialog_import_json_desc),
                )
                ImportFormatRow(
                    badge = stringResource(R.string.quotes_dialog_import_csv_label),
                    description = stringResource(R.string.quotes_dialog_import_csv_desc),
                )
                ImportFormatRow(
                    badge = stringResource(R.string.quotes_dialog_import_txt_label),
                    description = stringResource(R.string.quotes_dialog_import_txt_desc),
                )
                Text(
                    text = stringResource(
                        if (targetPoolName != null) {
                            R.string.quotes_dialog_import_target_note
                        } else {
                            R.string.quotes_dialog_import_merge_note
                        },
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                OutlinedButton(
                    onClick = onDownloadSampleCsv,
                    modifier = Modifier.defaultMinSize(minHeight = 48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.TableChart,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(AppSpacing.xs))
                    Text(stringResource(R.string.quotes_sample_csv))
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = onChooseFile,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.quotes_action_choose_file))
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.quotes_action_cancel))
            }
        },
    )
}

@Composable
private fun ImportFormatRow(
    badge: String,
    description: String,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.Top,
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        Surface(
            shape = MaterialTheme.shapes.small,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = badge,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
        }
        Text(
            text = description,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
internal fun DeletePoolConfirmDialog(
    pool: QuotePool,
    quoteCount: Int,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.quotes_dialog_delete_pool_title, pool.name)) },
        text = {
            Text(
                if (quoteCount > 0) {
                    pluralStringResource(R.plurals.quotes_dialog_delete_pool_body, quoteCount, quoteCount)
                } else {
                    stringResource(R.string.quotes_dialog_delete_pool_empty_body)
                },
            )
        },
        confirmButton = {
            TextButton(
                onClick = onConfirm,
                colors = ButtonDefaults.textButtonColors(
                    contentColor = MaterialTheme.colorScheme.error,
                ),
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(
                    stringResource(
                        if (pool.isBuiltIn) R.string.quotes_remove_pack else R.string.quotes_action_delete,
                    ),
                )
            }
        },
        dismissButton = {
            TextButton(
                onClick = onDismiss,
                modifier = Modifier.defaultMinSize(minHeight = 48.dp),
            ) {
                Text(stringResource(R.string.quotes_action_cancel))
            }
        },
    )
}
