package com.happypuppy.simplerandomreminders.ui.theme

import androidx.compose.material3.ColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import com.happypuppy.simplerandomreminders.domain.model.ReminderColor
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeContrastTest {

    private fun contrastRatio(foreground: Color, background: Color): Double {
        val effective = foreground.compositeOver(background)
        val l1 = effective.luminance().toDouble() + 0.05
        val l2 = background.luminance().toDouble() + 0.05
        return maxOf(l1, l2) / minOf(l1, l2)
    }

    private fun assertTextContrast(label: String, fg: Color, bg: Color) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$label contrast is %.2f:1 (need >= 4.5:1)".format(ratio), ratio >= 4.5)
    }

    private fun assertNonTextContrast(label: String, fg: Color, bg: Color) {
        val ratio = contrastRatio(fg, bg)
        assertTrue("$label contrast is %.2f:1 (need >= 3.0:1)".format(ratio), ratio >= 3.0)
    }

    private fun verifyScheme(name: String, s: ColorScheme) {
        assertTextContrast("$name onSurface/surface", s.onSurface, s.surface)
        assertTextContrast("$name onSurface/surfaceContainerLowest", s.onSurface, s.surfaceContainerLowest)
        assertTextContrast("$name onSurface/surfaceContainerLow", s.onSurface, s.surfaceContainerLow)
        assertTextContrast("$name onSurface/surfaceContainer", s.onSurface, s.surfaceContainer)
        assertTextContrast("$name onSurface/surfaceContainerHigh", s.onSurface, s.surfaceContainerHigh)
        assertTextContrast("$name onSurface/surfaceContainerHighest", s.onSurface, s.surfaceContainerHighest)
        assertTextContrast("$name onSurfaceVariant/surface", s.onSurfaceVariant, s.surface)
        assertTextContrast("$name onSurfaceVariant/surfaceContainerLow", s.onSurfaceVariant, s.surfaceContainerLow)
        assertTextContrast("$name onSurfaceVariant/surfaceContainerHighest", s.onSurfaceVariant, s.surfaceContainerHighest)
        assertTextContrast("$name onPrimary/primary", s.onPrimary, s.primary)
        assertTextContrast("$name onPrimaryContainer/primaryContainer", s.onPrimaryContainer, s.primaryContainer)
        assertTextContrast("$name onSecondary/secondary", s.onSecondary, s.secondary)
        assertTextContrast("$name onSecondaryContainer/secondaryContainer", s.onSecondaryContainer, s.secondaryContainer)
        assertTextContrast("$name onTertiary/tertiary", s.onTertiary, s.tertiary)
        assertTextContrast("$name onTertiaryContainer/tertiaryContainer", s.onTertiaryContainer, s.tertiaryContainer)
        assertTextContrast("$name onError/error", s.onError, s.error)
        assertTextContrast("$name onErrorContainer/errorContainer", s.onErrorContainer, s.errorContainer)
        assertNonTextContrast("$name primary/surface", s.primary, s.surface)
        assertNonTextContrast("$name outline/surface", s.outline, s.surface)
    }

    @Test
    fun lightBrandScheme_meetsWcagContrast() {
        verifyScheme("light", LightColorScheme)
    }

    @Test
    fun darkBrandScheme_meetsWcagContrast() {
        verifyScheme("dark", DarkColorScheme)
    }

    @Test
    fun reminderColorSwatches_checkmarkInkMeetsWcagNonTextContrast() {
        ReminderColor.entries.forEach { reminderColor ->
            assertNonTextContrast(
                label = "swatch ${reminderColor.name} checkmark",
                fg = reminderColor.onSwatchColor,
                bg = reminderColor.color,
            )
        }
    }
}
