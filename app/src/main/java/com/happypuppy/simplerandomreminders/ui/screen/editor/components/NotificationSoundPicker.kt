package com.happypuppy.simplerandomreminders.ui.screen.editor.components

import android.media.RingtoneManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext

@Composable
fun NotificationSoundPicker(
    soundUri: String?,
    onSoundSelected: (String?) -> Unit,
    onRequestSoundPicker: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val soundName = if (soundUri != null) {
        try {
            val ringtone = RingtoneManager.getRingtone(context, android.net.Uri.parse(soundUri))
            ringtone?.getTitle(context) ?: "Custom sound"
        } catch (_: Exception) {
            "Custom sound"
        }
    } else {
        "Default"
    }

    Column(modifier = modifier) {
        Text(
            text = "Notification Sound",
            style = MaterialTheme.typography.labelLarge,
        )
        ListItem(
            headlineContent = { Text(soundName) },
            leadingContent = {
                Icon(
                    Icons.Default.Notifications,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            trailingContent = {
                Icon(
                    Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = "Change sound",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onRequestSoundPicker),
        )
    }
}
