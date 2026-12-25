package com.nationvk.pythonmaster.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val CosmicDark = darkColorScheme(
    primary = Color(0xFF8B5CF6), secondary = Color(0xFF06B6D4),
    background = Color(0xFF09090F), surface = Color(0xFF171727),
    surfaceVariant = Color(0xFF202035), onPrimary = Color.White,
    onBackground = Color(0xFFF8FAFC), onSurface = Color(0xFFF8FAFC),
    error = Color(0xFFEF4444)
)
private val CosmicLight = lightColorScheme(
    primary = Color(0xFF7040D8), secondary = Color(0xFF087F98),
    background = Color(0xFFF8F7FC), surface = Color.White,
    surfaceVariant = Color(0xFFEDEAF5), onPrimary = Color.White,
    onBackground = Color(0xFF171322), onSurface = Color(0xFF171322),
    error = Color(0xFFB91C1C)
)

@Composable
fun PythonMasterTheme(themeMode: String = "system", content: @Composable () -> Unit) {
    val darkTheme = when (themeMode) {
        "dark" -> true
        "light" -> false
        else -> isSystemInDarkTheme()
    }
    MaterialTheme(colorScheme = if (darkTheme) CosmicDark else CosmicLight, content = content)
}
