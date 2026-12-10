package com.aetherplayer.music.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.aetherplayer.music.util.FolderList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import java.io.IOException

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "aether_prefs")

enum class ThemeMode { SYSTEM, LIGHT, DARK }
enum class SortOrder { TITLE, ARTIST, ALBUM, DURATION, DATE_ADDED }
enum class AccentColor { PURPLE, TEAL, BLUE, PINK, ORANGE, GREEN }

data class AppSettings(
    val isLoaded: Boolean = false,
    val onboardingCompleted: Boolean = false,
    val musicFolderUris: List<String> = emptyList(),
    val themeMode: ThemeMode = ThemeMode.DARK,
    val accentColor: AccentColor = AccentColor.PURPLE,
    val sortOrder: SortOrder = SortOrder.TITLE,
    val rememberPosition: Boolean = true
)

data class LastPlayback(
    val songId: String? = null,
    val positionMs: Long = 0L
)

class UserPreferencesRepository(private val context: Context) {

    private object Keys {
        val ONBOARDING_COMPLETED = booleanPreferencesKey("onboarding_completed")
        val MUSIC_FOLDER_URI = stringPreferencesKey("music_folder_uri")
        val MUSIC_FOLDER_URIS = stringSetPreferencesKey("music_folder_uris")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val ACCENT_COLOR = stringPreferencesKey("accent_color")
        val SORT_ORDER = stringPreferencesKey("sort_order")
        val REMEMBER_POSITION = booleanPreferencesKey("remember_position")
        val LAST_SONG_ID = stringPreferencesKey("last_song_stable_id")
        val LAST_POSITION_MS = longPreferencesKey("last_position_ms")
        val FAVORITE_IDS = stringSetPreferencesKey("favorite_stable_ids")
        val HISTORY = stringPreferencesKey("history_records")
    }

    private val data: Flow<Preferences> = context.dataStore.data.catch { error ->
        if (error is IOException) emit(emptyPreferences()) else throw error
    }

    val settings: Flow<AppSettings> = data.map { prefs ->
        AppSettings(
            isLoaded = true,
            onboardingCompleted = prefs[Keys.ONBOARDING_COMPLETED] ?: false,
            musicFolderUris = FolderList.fromPrefs(prefs[Keys.MUSIC_FOLDER_URIS], prefs[Keys.MUSIC_FOLDER_URI]),
            themeMode = prefs[Keys.THEME_MODE].toEnum(ThemeMode.DARK),
            accentColor = prefs[Keys.ACCENT_COLOR].toEnum(AccentColor.PURPLE),
            sortOrder = prefs[Keys.SORT_ORDER].toEnum(SortOrder.TITLE),
            rememberPosition = prefs[Keys.REMEMBER_POSITION] ?: true
        )
    }.distinctUntilChanged()

    val favoriteIds: Flow<Set<String>> = data
        .map { prefs -> prefs[Keys.FAVORITE_IDS] ?: emptySet() }
        .distinctUntilChanged()

    val history: Flow<List<HistoryRecord>> = data
        .map { prefs -> HistoryCodec.decode(prefs[Keys.HISTORY]) }
        .distinctUntilChanged()

    val lastPlayback: Flow<LastPlayback> = data
        .map { prefs -> LastPlayback(prefs[Keys.LAST_SONG_ID], prefs[Keys.LAST_POSITION_MS] ?: 0L) }
        .distinctUntilChanged()

    suspend fun completeOnboarding(folderUri: String?, themeMode: ThemeMode, accentColor: AccentColor) {
        context.dataStore.edit { prefs ->
            prefs.writeFolders(listOfNotNull(folderUri))
            prefs[Keys.THEME_MODE] = themeMode.name
            prefs[Keys.ACCENT_COLOR] = accentColor.name
            prefs[Keys.ONBOARDING_COMPLETED] = true
        }
    }

    suspend fun addMusicFolder(uri: String) {
        context.dataStore.edit { prefs ->
            val current = FolderList.fromPrefs(prefs[Keys.MUSIC_FOLDER_URIS], prefs[Keys.MUSIC_FOLDER_URI])
            prefs.writeFolders(FolderList.add(current, uri))
        }
    }

    suspend fun removeMusicFolder(uri: String) {
        context.dataStore.edit { prefs ->
            val current = FolderList.fromPrefs(prefs[Keys.MUSIC_FOLDER_URIS], prefs[Keys.MUSIC_FOLDER_URI])
            prefs.writeFolders(FolderList.remove(current, uri))
        }
    }

    // Siempre elimina la clave antigua de carpeta única: la migración ocurre en la primera escritura.
    private fun MutablePreferences.writeFolders(folders: List<String>) {
        if (folders.isEmpty()) remove(Keys.MUSIC_FOLDER_URIS) else this[Keys.MUSIC_FOLDER_URIS] = folders.toSet()
        remove(Keys.MUSIC_FOLDER_URI)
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

    suspend fun saveLastPlayback(songId: String, positionMs: Long) {
        context.dataStore.edit {
            it[Keys.LAST_SONG_ID] = songId
            it[Keys.LAST_POSITION_MS] = positionMs
        }
    }

    suspend fun clearLastPlayback() {
        context.dataStore.edit {
            it.remove(Keys.LAST_SONG_ID)
            it.remove(Keys.LAST_POSITION_MS)
        }
    }

    suspend fun toggleFavorite(songId: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.FAVORITE_IDS] ?: emptySet()
            prefs[Keys.FAVORITE_IDS] = if (songId in current) current - songId else current + songId
        }
    }

    suspend fun recordPlay(songId: String, playedAt: Long) {
        context.dataStore.edit { prefs ->
            val updated = HistoryCodec.record(HistoryCodec.decode(prefs[Keys.HISTORY]), songId, playedAt)
            prefs[Keys.HISTORY] = HistoryCodec.encode(updated)
        }
    }

    suspend fun clearHistory() {
        context.dataStore.edit { it.remove(Keys.HISTORY) }
    }

    suspend fun resetAll() {
        context.dataStore.edit { it.clear() }
    }

    private inline fun <reified T : Enum<T>> String?.toEnum(default: T): T =
        this?.let { value -> runCatching { enumValueOf<T>(value) }.getOrNull() } ?: default
}
