package com.aetherplayer.music.ui.theme

import androidx.compose.ui.graphics.Color
import com.aetherplayer.music.R
import com.aetherplayer.music.data.preferences.AccentColor

// ── Dark palette (premium / modern) ──────────────────────────────────────────
// Deeper base with a subtle cool undertone for a more contemporary music-app feel.
val AetherBackground = Color(0xFF0A0A0F)
val AetherSurface = Color(0xFF121218)
val AetherSurfaceVariant = Color(0xFF1C1C26)
val AetherOutline = Color(0xFF2E2E3A)
val AetherOnBackground = Color(0xFFF0F0F5)
val AetherOnSurface = Color(0xFFE6E6EE)
val AetherOnSurfaceVariant = Color(0xFF9B9BAD)

// Soft elevated surface used for cards / mini-player feel
val AetherElevated = Color(0xFF1A1A24)

fun AccentColor.toColor(): Color = when (this) {
    AccentColor.PURPLE -> Color(0xFF8B5CFF)   // slightly brighter, more vibrant
    AccentColor.TEAL   -> Color(0xFF00D4B8)
    AccentColor.BLUE   -> Color(0xFF5B9DFF)
    AccentColor.PINK   -> Color(0xFFFF5A9E)
    AccentColor.ORANGE -> Color(0xFFFF8A3D)
    AccentColor.GREEN  -> Color(0xFF5CFFB0)
}

fun AccentColor.toColorContainer(): Color = when (this) {
    AccentColor.PURPLE -> Color(0xFF24153A)
    AccentColor.TEAL   -> Color(0xFF0A2C28)
    AccentColor.BLUE   -> Color(0xFF0F1F38)
    AccentColor.PINK   -> Color(0xFF35101F)
    AccentColor.ORANGE -> Color(0xFF351A0A)
    AccentColor.GREEN  -> Color(0xFF0A2C1C)
}

/** Slightly muted version for secondary / icons that should not compete with primary. */
fun AccentColor.toSecondary(): Color = toColor().copy(alpha = 0.75f)

fun AccentColor.labelRes(): Int = when (this) {
    AccentColor.PURPLE -> R.string.accent_purple
    AccentColor.TEAL   -> R.string.accent_teal
    AccentColor.BLUE   -> R.string.accent_blue
    AccentColor.PINK   -> R.string.accent_pink
    AccentColor.ORANGE -> R.string.accent_orange
    AccentColor.GREEN  -> R.string.accent_green
}
