package com.aetherplayer.music.ui.theme

import android.app.Activity
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.aetherplayer.music.data.preferences.AccentColor
import com.aetherplayer.music.data.preferences.ThemeMode

@Composable
fun AetherTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    accent: AccentColor = AccentColor.PURPLE,
    content: @Composable () -> Unit
) {
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val primary = accent.toColor()
    val primaryContainer = accent.toColorContainer()

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = primary,
            secondary = primary.copy(alpha = 0.8f),
            background = AetherBackground,
            onBackground = AetherOnBackground,
            surface = AetherSurface,
            onSurface = AetherOnSurface,
            surfaceVariant = AetherSurfaceVariant,
            onSurfaceVariant = AetherOnSurfaceVariant,
            outline = AetherOutline,
            outlineVariant = AetherOutline.copy(alpha = 0.5f)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.15f),
            onPrimaryContainer = primary,
            secondary = primary.copy(alpha = 0.8f),
            background = Color(0xFFF8F8FC),
            onBackground = Color(0xFF1A1A22),
            surface = Color.White,
            onSurface = Color(0xFF1A1A22),
            surfaceVariant = Color(0xFFF0F0F5),
            onSurfaceVariant = Color(0xFF5A5A6A),
            outline = Color(0xFFD0D0D8)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            WindowCompat.getInsetsController(window, view).isAppearanceLightStatusBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AetherTypography,
        content = content
    )
}
