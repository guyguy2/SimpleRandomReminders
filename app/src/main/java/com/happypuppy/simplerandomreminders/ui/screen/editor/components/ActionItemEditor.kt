package com.happypuppy.simplerandomreminders.ui.screen.editor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.happypuppy.simplerandomreminders.domain.model.ActionItem

@Composable
fun ActionItemEditor(
    actionItems: List<ActionItem>,
    onQuestionChanged: (Int, String) -> Unit,
    onRemoveItem: (Int) -> Unit,
    onAddItem: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "Action Items (Yes/No questions)",
            style = MaterialTheme.typography.labelLarge,
        )
        actionItems.forEachIndexed { index, item ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OutlinedTextField(
                    value = item.question,
                    onValueChange = { onQuestionChanged(index, it) },
                    modifier = Modifier.weight(1f),
                    placeholder = { Text("e.g., Did I stretch?") },
                    singleLine = true,
                )
                IconButton(onClick = { onRemoveItem(index) }) {
                    Icon(Icons.Default.Close, contentDescription = "Remove")
                }
            }
        }
        if (actionItems.size < 3) {
            TextButton(onClick = onAddItem) {
                Icon(Icons.Default.Add, contentDescription = null)
                Text("Add action item")
            }
        }
    }
}
