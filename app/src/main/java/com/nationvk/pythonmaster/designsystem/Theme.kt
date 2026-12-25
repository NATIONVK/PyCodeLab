package com.nationvk.pythonmaster.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private data class AccentPair(val dark: Color, val light: Color, val secondary: Color)

private fun accentFor(name: String) = when (name) {
    "blue" -> AccentPair(Color(0xFF60A5FA), Color(0xFF2563EB), Color(0xFF0891B2))
    "green" -> AccentPair(Color(0xFF4ADE80), Color(0xFF15803D), Color(0xFF0D9488))
    "pink" -> AccentPair(Color(0xFFF472B6), Color(0xFFBE185D), Color(0xFF9333EA))
    "amber" -> AccentPair(Color(0xFFFBBF24), Color(0xFFB45309), Color(0xFFEA580C))
    else -> AccentPair(Color(0xFF8B5CF6), Color(0xFF7040D8), Color(0xFF06B6D4))
}

@Composable
fun PythonMasterTheme(
    themeMode: String = "system",
    accentColor: String = "purple",
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    val accent = accentFor(accentColor)
    val scheme = if (darkTheme) {
        darkColorScheme(
            primary = accent.dark, secondary = accent.secondary,
            background = Color(0xFF09090F), surface = Color(0xFF171727),
            surfaceVariant = Color(0xFF202035), onPrimary = Color.White,
            onBackground = Color(0xFFF8FAFC), onSurface = Color(0xFFF8FAFC),
            error = Color(0xFFEF4444)
        )
    } else {
        lightColorScheme(
            primary = accent.light, secondary = accent.secondary,
            background = Color(0xFFF8F7FC), surface = Color.White,
            surfaceVariant = Color(0xFFEDEAF5), onPrimary = Color.White,
            onBackground = Color(0xFF171322), onSurface = Color(0xFF171322),
            error = Color(0xFFB91C1C)
        )
    }
    MaterialTheme(colorScheme = scheme, content = content)
}
