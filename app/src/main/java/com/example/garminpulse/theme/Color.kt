package com.example.garminpulse.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

enum class AppThemeMode(val label: String) {
    AUTO("Auto"),
    LIGHT("Hell"),
    DARK("Dunkel"),
}

object GarminThemeState {
    var themeMode by mutableStateOf(AppThemeMode.AUTO)
    var isSystemDark by mutableStateOf(false)
    val isLightMode: Boolean
        get() = when (themeMode) {
            AppThemeMode.AUTO -> !isSystemDark
            AppThemeMode.LIGHT -> true
            AppThemeMode.DARK -> false
        }
}

// Core AMOLED & Light Slate Surfaces (reactive to Light/Dark Mode - Google Health / Material You palette)
val BgDeepAmoled: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFF3F6FB) else Color(0xFF0B0F17)
val BgDarkSlate: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFF6F8FC) else Color(0xFF0E1420)
val SurfaceCard: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFFFFFFF) else Color(0xFF172030)
val SurfaceCardElevated: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFEEF3F9) else Color(0xFF202C42)
val SurfaceBorder: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFE2E8F0) else Color(0xFF283650)

// Accent & Metric Colors (Adjusted in Light Mode for crisp contrast on white cards)
val GarminCyan: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF0088CC) else Color(0xFF00D2FF)
val GarminBlue: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF1565C0) else Color(0xFF1E88E5)
val EpixEmerald: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF00A854) else Color(0xFF00E676)
val ReadinessGreen: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF009688) else Color(0xFF1DE9B6)
val SolarAmber: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFD97706) else Color(0xFFFFB300)
val StressOrange: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFEA580C) else Color(0xFFFF6D00)
val HeartCrimson: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFE11D48) else Color(0xFFFF4081)
val HrvViolet: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF7C3AED) else Color(0xFFB388FF)
val SleepIndigo: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF3F51B5) else Color(0xFF536DFE)
val CoachGold: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFFB45309) else Color(0xFFFFD54F)

// Text Colors
val TextPrimary: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF0F172A) else Color(0xFFF3F7FA)
val TextSecondary: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF475569) else Color(0xFF94A3B8)
val TextMuted: Color
    get() = if (GarminThemeState.isLightMode) Color(0xFF64748B) else Color(0xFF64748B)

// Heart Rate Zone Colors
val Zone1Gray = Color(0xFF90A4AE)
val Zone2Blue = Color(0xFF29B6F6)
val Zone3Green = Color(0xFF66BB6A)
val Zone4Orange = Color(0xFFFFA726)
val Zone5Red = Color(0xFFEF5350)
