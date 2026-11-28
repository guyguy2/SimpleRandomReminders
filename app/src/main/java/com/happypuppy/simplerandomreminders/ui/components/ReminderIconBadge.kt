package com.happypuppy.simplerandomreminders.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import com.happypuppy.simplerandomreminders.ui.theme.color

/**
 * Compact tinted icon badge showing an optional user-chosen emoji, falling back to a
 * high-contrast AutoAwesome (rotating quote) or Notifications icon when no emoji is set.
 * Uses [defaultMinSize] so emojis never clip at 2.0x font scale.
 */
@Composable
fun ReminderIconBadge(
    color: ReminderColor,
    iconEmoji: String?,
    isRotatingQuote: Boolean,
    modifier: Modifier = Modifier,
    isActive: Boolean = true,
    size: Dp = 44.dp,
) {
    val accent = color.color
    val containerColor = if (isActive) {
        accent.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val borderColor = if (isActive) {
        accent.copy(alpha = 0.45f)
    } else {
        MaterialTheme.colorScheme.outlineVariant
    }
    val fallbackTint = if (isActive) {
        MaterialTheme.colorScheme.onSurface
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .defaultMinSize(minWidth = size, minHeight = size)
            .clearAndSetSemantics {},
        shape = MaterialTheme.shapes.medium,
        color = containerColor,
        border = BorderStroke(1.dp, borderColor),
    ) {
        Box(
            modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp),
            contentAlignment = Alignment.Center,
        ) {
            val emoji = iconEmoji?.trim()
            if (!emoji.isNullOrEmpty()) {
                Text(
                    text = emoji,
                    style = MaterialTheme.typography.titleLarge,
                )
            } else {
                Icon(
                    imageVector = if (isRotatingQuote) {
                        Icons.Default.AutoAwesome
                    } else {
                        Icons.Default.Notifications
                    },
                    contentDescription = null,
                    tint = fallbackTint,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
