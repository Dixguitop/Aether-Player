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
        ThemeMode.LIGHT  -> false
        ThemeMode.DARK   -> true
    }

    val primary = accent.toColor()
    val primaryContainer = accent.toColorContainer()
    val secondary = accent.toSecondary()

    val colorScheme = if (darkTheme) {
        darkColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primaryContainer,
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = primaryContainer.copy(alpha = 0.7f),
            onSecondaryContainer = primary,
            tertiary = primary.copy(alpha = 0.65f),
            onTertiary = Color.White,
            background = AetherBackground,
            onBackground = AetherOnBackground,
            surface = AetherSurface,
            onSurface = AetherOnSurface,
            surfaceVariant = AetherSurfaceVariant,
            onSurfaceVariant = AetherOnSurfaceVariant,
            surfaceContainerLowest = AetherBackground,
            surfaceContainerLow = AetherSurface,
            surfaceContainer = AetherElevated,
            surfaceContainerHigh = AetherSurfaceVariant,
            surfaceContainerHighest = Color(0xFF242430),
            outline = AetherOutline,
            outlineVariant = AetherOutline.copy(alpha = 0.45f),
            inverseSurface = AetherOnSurface,
            inverseOnSurface = AetherBackground,
            inversePrimary = primaryContainer,
            scrim = Color.Black.copy(alpha = 0.6f)
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = Color.White,
            primaryContainer = primary.copy(alpha = 0.14f),
            onPrimaryContainer = primary,
            secondary = secondary,
            onSecondary = Color.White,
            secondaryContainer = primary.copy(alpha = 0.10f),
            onSecondaryContainer = primary,
            tertiary = primary.copy(alpha = 0.55f),
            onTertiary = Color.White,
            background = Color(0xFFF7F7FB),
            onBackground = Color(0xFF14141C),
            surface = Color(0xFFFFFFFF),
            onSurface = Color(0xFF14141C),
            surfaceVariant = Color(0xFFEEEEF4),
            onSurfaceVariant = Color(0xFF55556A),
            surfaceContainerLowest = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF9F9FC),
            surfaceContainer = Color(0xFFF2F2F7),
            surfaceContainerHigh = Color(0xFFECECF2),
            surfaceContainerHighest = Color(0xFFE4E4EC),
            outline = Color(0xFFC8C8D4),
            outlineVariant = Color(0xFFDCDCE6),
            inverseSurface = Color(0xFF2A2A34),
            inverseOnSurface = Color(0xFFF0F0F5),
            inversePrimary = primary,
            scrim = Color.Black.copy(alpha = 0.4f)
        )
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = (view.context as Activity).window
            window.statusBarColor = Color.Transparent.toArgb()
            window.navigationBarColor = Color.Transparent.toArgb()
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !darkTheme
            insetsController.isAppearanceLightNavigationBars = !darkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = AetherTypography,
        content = content
    )
}
