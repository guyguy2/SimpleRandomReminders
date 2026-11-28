package com.happypuppy.simplerandomreminders.ui.theme

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.font.FontWeight
import com.happypuppy.simplerandomreminders.util.formatMinutes
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.File
import java.util.Locale

class TypographyAndSurfaceTest {

    @Test
    fun typography_hasValidLineHeightAndReadableWeights() {
        val styles = listOf(
            "displayLarge" to Typography.displayLarge,
            "displayMedium" to Typography.displayMedium,
            "displaySmall" to Typography.displaySmall,
            "headlineLarge" to Typography.headlineLarge,
            "headlineMedium" to Typography.headlineMedium,
            "headlineSmall" to Typography.headlineSmall,
            "titleLarge" to Typography.titleLarge,
            "titleMedium" to Typography.titleMedium,
            "titleSmall" to Typography.titleSmall,
            "bodyLarge" to Typography.bodyLarge,
            "bodyMedium" to Typography.bodyMedium,
            "bodySmall" to Typography.bodySmall,
            "labelLarge" to Typography.labelLarge,
            "labelMedium" to Typography.labelMedium,
            "labelSmall" to Typography.labelSmall,
        )
        styles.forEach { (name, style) ->
            assertTrue("$name must define explicit sp lineHeight", style.lineHeight.isSp)
            assertTrue(
                "$name lineHeight (${style.lineHeight}) should be >= 1.10x fontSize (${style.fontSize})",
                style.lineHeight.value >= style.fontSize.value * 1.10f,
            )
        }

        listOf(
            Typography.bodyLarge,
            Typography.bodyMedium,
            Typography.bodySmall,
            Typography.labelLarge,
            Typography.labelMedium,
            Typography.labelSmall,
        ).forEach { style ->
            val weight = style.fontWeight?.weight ?: FontWeight.Normal.weight
            assertTrue("Body/label weight ($weight) must be >= 400 for dark-mode legibility", weight >= 400)
        }
    }

    @Test
    fun darkSurfaceContainers_stepUpMonotonicallyInLuminance() {
        val ladder = listOf(
            DarkColorScheme.surfaceContainerLowest,
            DarkColorScheme.surfaceContainerLow,
            DarkColorScheme.surfaceContainer,
            DarkColorScheme.surfaceContainerHigh,
            DarkColorScheme.surfaceContainerHighest,
        ).map { it.luminance() }

        assertTrue(
            "Dark surface containers must brighten monotonically: $ladder",
            ladder.zipWithNext().all { (a, b) -> b >= a },
        )
    }

    @Test
    fun splashBackgroundXml_matchesThemeBackgroundColors() {
        val lightColorsXml = File("src/main/res/values/colors.xml").readText()
        val darkColorsXml = File("src/main/res/values-night/colors.xml").readText()

        val expectedLightHex = colorToHex(LightColorScheme.background)
        val expectedDarkHex = colorToHex(DarkColorScheme.background)

        assertTrue(
            "values/colors.xml splash_background must match LightColorScheme.background ($expectedLightHex)",
            lightColorsXml.contains(expectedLightHex, ignoreCase = true),
        )
        assertTrue(
            "values-night/colors.xml splash_background must match DarkColorScheme.background ($expectedDarkHex)",
            darkColorsXml.contains(expectedDarkHex, ignoreCase = true),
        )
    }

    @Test
    fun formatMinutes_formats12HourClockBoundaries() {
        assertEquals("12:00 AM", formatMinutes(0, Locale.US))
        assertEquals("9:00 AM", formatMinutes(540, Locale.US))
        assertEquals("12:00 PM", formatMinutes(720, Locale.US))
        assertEquals("9:00 PM", formatMinutes(1260, Locale.US))
        assertEquals("11:59 PM", formatMinutes(1439, Locale.US))
    }

    private fun colorToHex(color: Color): String =
        String.format(Locale.US, "#%08X", color.toArgb())
}
