package com.happypuppy.simplerandomreminders.ui.screen.editor.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalLocale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.ui.theme.AppSpacing
import java.time.DayOfWeek
import java.time.format.TextStyle

private val ALL_DAYS = DayOfWeek.entries.toSet()
private val WEEKDAYS = setOf(
    DayOfWeek.MONDAY,
    DayOfWeek.TUESDAY,
    DayOfWeek.WEDNESDAY,
    DayOfWeek.THURSDAY,
    DayOfWeek.FRIDAY,
)
private val WEEKENDS = setOf(DayOfWeek.SATURDAY, DayOfWeek.SUNDAY)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun DayOfWeekSelector(
    selectedDays: Set<DayOfWeek>,
    onDayToggled: (DayOfWeek) -> Unit,
    onDaysSelected: (Set<DayOfWeek>) -> Unit,
    modifier: Modifier = Modifier,
) {
    val locale = LocalLocale.current.platformLocale

    Column(modifier = modifier) {
        Text(
            text = stringResource(R.string.editor_active_days_label),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(AppSpacing.xs))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            FilterChip(
                selected = selectedDays == ALL_DAYS,
                onClick = { onDaysSelected(ALL_DAYS) },
                label = { Text(stringResource(R.string.days_every_day)) },
            )
            FilterChip(
                selected = selectedDays == WEEKDAYS,
                onClick = { onDaysSelected(WEEKDAYS) },
                label = { Text(stringResource(R.string.days_weekdays)) },
            )
            FilterChip(
                selected = selectedDays == WEEKENDS,
                onClick = { onDaysSelected(WEEKENDS) },
                label = { Text(stringResource(R.string.days_weekends)) },
            )
        }

        Spacer(modifier = Modifier.height(AppSpacing.sm))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(AppSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(AppSpacing.xs),
        ) {
            DayOfWeek.entries.forEach { day ->
                val shortLabel = day.getDisplayName(TextStyle.SHORT, locale)
                val fullName = day.getDisplayName(TextStyle.FULL, locale)
                FilterChip(
                    selected = selectedDays.contains(day),
                    onClick = { onDayToggled(day) },
                    label = {
                        Text(
                            text = shortLabel,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                        )
                    },
                    modifier = Modifier
                        .defaultMinSize(minWidth = 48.dp, minHeight = 48.dp)
                        .semantics { contentDescription = fullName },
                )
            }
        }
    }
}
