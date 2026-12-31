package com.example.garminpulse

import android.content.Context
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.toArgb
import com.example.garminpulse.theme.AppThemeMode
import com.example.garminpulse.theme.GarminPulseTheme
import com.example.garminpulse.theme.GarminThemeState

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)

    val prefs = getSharedPreferences("garmin_pulse_prefs", Context.MODE_PRIVATE)
    val savedMode = prefs.getString("theme_mode", AppThemeMode.AUTO.name)
    GarminThemeState.themeMode = runCatching {
      AppThemeMode.valueOf(savedMode ?: AppThemeMode.AUTO.name)
    }.getOrDefault(AppThemeMode.AUTO)

    setContent {
      GarminThemeState.isSystemDark = isSystemInDarkTheme()
      val isLight = GarminThemeState.isLightMode

      DisposableEffect(isLight) {
        enableEdgeToEdge(
          statusBarStyle = if (isLight) {
            SystemBarStyle.light(
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT,
            )
          } else {
            SystemBarStyle.dark(
              android.graphics.Color.TRANSPARENT,
            )
          },
          navigationBarStyle = if (isLight) {
            SystemBarStyle.light(
              android.graphics.Color.TRANSPARENT,
              android.graphics.Color.TRANSPARENT,
            )
          } else {
            SystemBarStyle.dark(
              android.graphics.Color.TRANSPARENT,
            )
          },
        )
        onDispose {}
      }

      GarminPulseTheme {
        Surface(
          modifier = Modifier.fillMaxSize(),
          color = MaterialTheme.colorScheme.background,
        ) {
          MainNavigation()
        }
      }
    }
  }
}
