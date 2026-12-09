package com.aetherplayer.music.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aether_prefs")

enum class ThemeMode {
    SYSTEM, LIGHT, DARK
}

enum class SortOrder {
    TITLE, ARTIST, ALBUM, DURATION, DATE_ADDED
}

enum class AccentColor {
    PURPLE, TEAL, BLUE, PINK, ORANGE, GREEN
}

data class AppPreferences(
    val onboardingCompleted: Boolean = false,
    val musicFolderUri: String? = null,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AccentColor = AccentColor.PURPLE,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val rememberPosition: Boolean = true,
    val lastSongId: Long = -1L,
    val lastPositionMs: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val MUSIC_FOLDER_URI = stringPreferencesKey("music_folder_uri")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val REMEMBER_POSITION = booleanPreferencesKey("remember_position")
        val LAST_SONG_ID = longPreferencesKey("last_song_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
    }

    val preferencesFlow: Flow<AppPreferences> = context.dataStore.data.map { prefs ->
        AppPreferences(
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            musicFolderUri = prefs[Keys.MUSIC_FOLDER_URI],
            themeMode = prefs[Keys.THEME_MODE]?.let {
                runCatching { ThemeMode.valueOf(it) }.getOrDefault(ThemeMode.DARK)
            } ?: ThemeMode.DARK,
            accentColor = prefs[Keys.ACCENT_COLOR]?.let {
                runCatching { AccentColor.valueOf(it) }.getOrDefault(AccentColor.PURPLE)
            } ?: AccentColor.PURPLE,
            sortOrder = prefs[Keys.SORT_ORDER]?.let {
                runCatching { SortOrder.valueOf(it) }.getOrDefault(SortOrder.TITLE)
            } ?: SortOrder.TITLE,
            rememberPosition = prefs[Keys.REMEMBER_POSITION] ?: true,
            lastSongId = prefs[Keys.LAST_SONG_ID] ?: -1L,
            lastPositionMs = prefs[Keys.LAST_POSITION_MS] ?: 0L
        )
    }

    suspend fun setOnboardingCompleted(completed: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_COMPLETED] = completed }
    }

    suspend fun setMusicFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri != null) it[Keys.MUSIC_FOLDER_URI] = uri
            else it.remove(Keys.MUSIC_FOLDER_URI)
        }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setAccentColor(color: AccentColor) {
        context.dataStore.edit { it[Keys.ACCENT_COLOR] = color.name }
    }

    suspend fun setSortOrder(order: SortOrder) {
        context.dataStore.edit { it[Keys.SORT_ORDER] = order.name }
    }

    suspend fun setRememberPosition(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REMEMBER_POSITION] = enabled }
    }

    suspend fun saveLastPlayback(songId: Long, positionMs: Long) {
        context.dataStore.edit {
            it[Keys.LAST_SONG_ID] = songId
            it[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }
}
