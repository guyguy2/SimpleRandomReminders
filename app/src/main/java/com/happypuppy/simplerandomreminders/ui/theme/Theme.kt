package com.happypuppy.simplerandomreminders.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import com.happypuppy.simplerandomreminders.domain.model.DarkModePreference

private val LightColorScheme = lightColorScheme(
    primary = Teal40,
    onPrimary = Color.White,
    primaryContainer = Teal80,
    onPrimaryContainer = Teal10,
    secondary = Orange40,
    onSecondary = Color.White,
    secondaryContainer = Orange80,
    onSecondaryContainer = Orange20,
    tertiary = Teal60,
    onTertiary = Color.White,
    background = Neutral99,
    onBackground = Neutral10,
    surface = Neutral99,
    onSurface = Neutral10,
    surfaceVariant = Neutral90,
    onSurfaceVariant = Neutral40,
    outline = Neutral60,
    outlineVariant = Neutral80,
)

private val DarkColorScheme = darkColorScheme(
    primary = Teal60,
    onPrimary = Teal10,
    primaryContainer = Teal20,
    onPrimaryContainer = Teal80,
    secondary = Orange60,
    onSecondary = Orange20,
    secondaryContainer = Orange30,
    onSecondaryContainer = Orange80,
    tertiary = Teal80,
    onTertiary = Teal20,
    background = Neutral4,
    onBackground = Neutral90,
    surface = Neutral4,
    onSurface = Neutral90,
    surfaceVariant = Neutral20,
    onSurfaceVariant = Neutral80,
    outline = Neutral60,
    outlineVariant = Neutral40,
)

@Composable
fun SimpleRandomRemindersTheme(
    darkModePreference: DarkModePreference = DarkModePreference.SYSTEM,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val darkTheme = when (darkModePreference) {
        DarkModePreference.SYSTEM -> isSystemInDarkTheme()
        DarkModePreference.LIGHT -> false
        DarkModePreference.DARK -> true
    }

    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            val context = LocalContext.current
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        darkTheme -> DarkColorScheme
        else -> LightColorScheme
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = Typography,
        content = content,
    )
}
