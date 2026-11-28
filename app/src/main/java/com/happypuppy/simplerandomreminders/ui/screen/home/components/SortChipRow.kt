package com.happypuppy.simplerandomreminders.ui.screen.home.components

import androidx.annotation.StringRes
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.domain.model.SortMode
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing

@get:StringRes
private val SortMode.labelRes: Int
    get() = when (this) {
        SortMode.DATE_NEWEST -> R.string.sort_newest
        SortMode.DATE_OLDEST -> R.string.sort_oldest
        SortMode.ALPHABETICAL -> R.string.sort_alphabetical
        SortMode.COLOR -> R.string.sort_color
    }

@Composable
fun SortChipRow(
    currentSort: SortMode,
    onSortSelected: (SortMode) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
    ) {
        SortMode.entries.forEach { mode ->
            FilterChip(
                selected = mode == currentSort,
                onClick = { onSortSelected(mode) },
                label = { Text(stringResource(mode.labelRes)) },
            )
        }
    }
}
