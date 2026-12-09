package com.aetherplayer.music.ui.theme

import androidx.compose.ui.graphics.Color
import com.aetherplayer.music.R
import com.aetherplayer.music.data.preferences.AccentColor

val AetherBackground = Color(0xFF0D0D12)
val AetherSurface = Color(0xFF16161E)
val AetherSurfaceVariant = Color(0xFF1E1E2A)
val AetherOutline = Color(0xFF2A2A38)
val AetherOnBackground = Color(0xFFE8E8F0)
val AetherOnSurface = Color(0xFFE0E0E8)
val AetherOnSurfaceVariant = Color(0xFFA0A0B0)

fun AccentColor.toColor(): Color = when (this) {
    AccentColor.PURPLE -> Color(0xFF7C4DFF)
    AccentColor.TEAL -> Color(0xFF00BFA5)
    AccentColor.BLUE -> Color(0xFF448AFF)
    AccentColor.PINK -> Color(0xFFFF4081)
    AccentColor.ORANGE -> Color(0xFFFF6D00)
    AccentColor.GREEN -> Color(0xFF69F0AE)
}

fun AccentColor.toColorContainer(): Color = when (this) {
    AccentColor.PURPLE -> Color(0xFF2A1A4A)
    AccentColor.TEAL -> Color(0xFF0A2E2A)
    AccentColor.BLUE -> Color(0xFF0A1E3A)
    AccentColor.PINK -> Color(0xFF3A0A1E)
    AccentColor.ORANGE -> Color(0xFF3A1E0A)
    AccentColor.GREEN -> Color(0xFF0A2E1A)
}

fun AccentColor.labelRes(): Int = when (this) {
    AccentColor.PURPLE -> R.string.accent_purple
    AccentColor.TEAL -> R.string.accent_teal
    AccentColor.BLUE -> R.string.accent_blue
    AccentColor.PINK -> R.string.accent_pink
    AccentColor.ORANGE -> R.string.accent_orange
    AccentColor.GREEN -> R.string.accent_green
}
