package com.example.garminpulse.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val GarminAmoledColorScheme = darkColorScheme(
    primary = Color(0xFF00D2FF),
    onPrimary = Color(0xFF001F29),
    primaryContainer = Color(0xFF004D61),
    onPrimaryContainer = Color(0xFFB8EAFF),
    secondary = Color(0xFF00E676),
    onSecondary = Color(0xFF00210E),
    secondaryContainer = Color(0xFF005227),
    onSecondaryContainer = Color(0xFF9FF6B8),
    tertiary = Color(0xFFB388FF),
    onTertiary = Color(0xFF22005D),
    background = Color(0xFF0B111C),
    onBackground = Color(0xFFF3F7FA),
    surface = Color(0xFF131C2E),
    onSurface = Color(0xFFF3F7FA),
    surfaceVariant = Color(0xFF1A263D),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF243452),
)

private val GarminLightColorScheme = lightColorScheme(
    primary = Color(0xFF0088CC),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFD8F2FF),
    onPrimaryContainer = Color(0xFF002B42),
    secondary = Color(0xFF00A854),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD4F8E3),
    onSecondaryContainer = Color(0xFF003317),
    tertiary = Color(0xFF7C3AED),
    onTertiary = Color.White,
    background = Color(0xFFF4F7FB),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFEBF1F8),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFD2DFEE),
)

@Composable
fun GarminPulseTheme(
    content: @Composable () -> Unit,
) {
    val scheme = if (GarminThemeState.isLightMode) GarminLightColorScheme else GarminAmoledColorScheme
    MaterialTheme(
        colorScheme = scheme,
        typography = Typography,
        content = content
    )
}
