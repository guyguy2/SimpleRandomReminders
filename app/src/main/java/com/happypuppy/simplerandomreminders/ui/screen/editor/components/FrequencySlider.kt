package com.happypuppy.simplerandomreminders.ui.screen.editor.components

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.SliderState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.happypuppy.simplerandomreminders.R
import com.happypuppy.simplerandomreminders.ui.theme.tabular
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FrequencySlider(
    frequency: Int,
    onFrequencyChanged: (Int) -> Unit,
    modifier: Modifier = Modifier,
    label: String = stringResource(R.string.editor_frequency_label),
) {
    val sliderState = remember {
        SliderState(
            value = frequency.toFloat().coerceIn(1f, 9f),
            steps = 7,
            trackRange = 1f..9f,
        )
    }

    LaunchedEffect(frequency) {
        val target = frequency.toFloat().coerceIn(1f, 9f)
        if (sliderState.value.roundToInt() != frequency) {
            sliderState.value = target
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = stringResource(R.string.editor_frequency_value, frequency),
                style = MaterialTheme.typography.titleSmall.tabular(),
                color = MaterialTheme.colorScheme.primary,
            )
        }
        Slider(
            state = sliderState,
            onValueChange = { newValue ->
                sliderState.value = newValue
                val stepped = newValue.roundToInt().coerceIn(1, 9)
                if (stepped != frequency) {
                    onFrequencyChanged(stepped)
                }
            },
            modifier = Modifier.fillMaxWidth(),
            colors = SliderDefaults.colors(
                activeTickColor = MaterialTheme.colorScheme.onPrimary,
                inactiveTickColor = MaterialTheme.colorScheme.outlineVariant,
            ),
        )
    }
}
