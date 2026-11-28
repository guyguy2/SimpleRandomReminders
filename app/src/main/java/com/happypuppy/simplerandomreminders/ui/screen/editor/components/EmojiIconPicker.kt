package com.happypuppy.simplerandomreminders.ui.screen.editor.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.ui.components.ReminderIconBadge
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing

data class EmojiSuggestion(
    val emoji: String,
    @param:StringRes val labelRes: Int,
)

val curatedEmojiSuggestions: List<EmojiSuggestion> = listOf(
    EmojiSuggestion("\uD83D\uDCA7", R.string.emoji_label_water),
    EmojiSuggestion("\uD83D\uDCAA", R.string.emoji_label_workout),
    EmojiSuggestion("\uD83E\uDDD8", R.string.emoji_label_stretch),
    EmojiSuggestion("\uD83C\uDF3F", R.string.emoji_label_mindfulness),
    EmojiSuggestion("\u2600\uFE0F", R.string.emoji_label_positivity),
    EmojiSuggestion("\u2728", R.string.emoji_label_inspiration),
    EmojiSuggestion("\uD83D\uDE80", R.string.emoji_label_motivation),
    EmojiSuggestion("\uD83D\uDE4F", R.string.emoji_label_gratitude),
    EmojiSuggestion("\uD83C\uDFDB\uFE0F", R.string.emoji_label_stoic),
    EmojiSuggestion("\uD83C\uDFAF", R.string.emoji_label_habits),
    EmojiSuggestion("\uD83D\uDCDA", R.string.emoji_label_reading),
    EmojiSuggestion("\u2764\uFE0F", R.string.emoji_label_self_care),
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun EmojiIconPicker(
    selectedEmoji: String?,
    selectedColor: ReminderColor,
    isRotatingQuote: Boolean,
    onEmojiChanged: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(R.string.editor_icon_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(AppSpacing.sm))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ReminderIconBadge(
                color = selectedColor,
                iconEmoji = selectedEmoji,
                isRotatingQuote = isRotatingQuote,
                size = 52.dp,
            )
            Spacer(modifier = Modifier.width(AppSpacing.md))
            OutlinedTextField(
                value = selectedEmoji.orEmpty(),
                onValueChange = onEmojiChanged,
                modifier = Modifier.weight(1f),
                label = { Text(stringResource(R.string.editor_icon_field_label)) },
                placeholder = { Text(stringResource(R.string.editor_icon_placeholder)) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Text),
                trailingIcon = if (!selectedEmoji.isNullOrEmpty()) {
                    {
                        IconButton(onClick = { onEmojiChanged("") }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(R.string.cd_clear_icon),
                            )
                        }
                    }
                } else {
                    null
                },
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.sm))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.xs),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            curatedEmojiSuggestions.forEach { suggestion ->
                val isSelected = selectedEmoji == suggestion.emoji
                val label = stringResource(suggestion.labelRes)
                // At least 48dp x 48dp touch target, expanding gracefully at 2.0x font scale.
                Box(
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .clip(MaterialTheme.shapes.medium)
                        .toggleable(
                            value = isSelected,
                            role = Role.Checkbox,
                            onValueChange = { checked ->
                                onEmojiChanged(if (checked) suggestion.emoji else "")
                            },
                        )
                        .semantics { contentDescription = label },
                    contentAlignment = Alignment.Center,
                ) {
                    Surface(
                        modifier = Modifier.defaultMinSize(minWidth = 44.dp, minHeight = 44.dp),
                        shape = MaterialTheme.shapes.medium,
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainerLow
                        },
                        border = BorderStroke(
                            width = if (isSelected) 2.dp else 1.dp,
                            color = if (isSelected) {
                                MaterialTheme.colorScheme.primary
                            } else {
                                MaterialTheme.colorScheme.outlineVariant
                            },
                        ),
                    ) {
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 6.dp, vertical = 4.dp)
                                .clearAndSetSemantics {},
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = suggestion.emoji,
                                style = MaterialTheme.typography.titleMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}
