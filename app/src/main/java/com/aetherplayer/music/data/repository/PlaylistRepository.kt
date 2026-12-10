package com.aetherplayer.music.data.repository

import android.content.Context
import android.util.Log
import com.aetherplayer.music.data.model.MAX_PLAYLIST_NAME_LENGTH
import com.aetherplayer.music.data.model.Playlist
import com.aetherplayer.music.data.playlist.PlaylistCodec
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import java.io.IOException
import java.util.UUID

data class PlaylistState(
    val isLoaded: Boolean = false,
    val playlists: List<Playlist> = emptyList()
)

enum class AddResult { ADDED, ALREADY_PRESENT, FAILED }

/**
 * Única fuente de verdad de las listas de reproducción. Cada cambio se escribe a disco
 * (archivo temporal + renombrado) ANTES de publicarse, y las operaciones se serializan con un Mutex.
 */
class PlaylistRepository(context: Context, private val scope: CoroutineScope) {

    private val file = File(context.filesDir, FILE_NAME)
    private val temporaryFile = File(context.filesDir, "$FILE_NAME.tmp")
    private val backupFile = File(context.filesDir, "$FILE_NAME.bak")
    private val mutex = Mutex()

    private val _state = MutableStateFlow(PlaylistState())
    val state: StateFlow<PlaylistState> = _state.asStateFlow()

    fun start() {
        scope.launch(Dispatchers.IO) { mutex.withLock { loadIfNeeded() } }
    }

    suspend fun create(name: String, firstSongId: String? = null): Playlist? {
        val cleaned = cleanName(name) ?: return null
        val now = System.currentTimeMillis()
        val playlist = Playlist(UUID.randomUUID().toString(), cleaned, listOfNotNull(firstSongId), now, now)
        return if (mutate { it + playlist }) playlist else null
    }

    suspend fun rename(id: String, name: String): Boolean {
        val cleaned = cleanName(name) ?: return false
        val now = System.currentTimeMillis()
        return mutate { list ->
            if (list.none { it.id == id }) {
                null
            } else {
                list.map { if (it.id == id) it.copy(name = cleaned, updatedAt = now) else it }
            }
        }
    }

    suspend fun delete(id: String): Boolean = mutate { list ->
        if (list.none { it.id == id }) null else list.filterNot { it.id == id }
    }

    suspend fun addSong(id: String, songId: String): AddResult {
        var alreadyPresent = false
        val now = System.currentTimeMillis()
        val changed = mutate { list ->
            val target = list.firstOrNull { it.id == id }
            when {
                target == null -> null
                songId in target.songIds -> {
                    alreadyPresent = true
                    null
                }
                else -> list.map { if (it.id == id) it.copy(songIds = it.songIds + songId, updatedAt = now) else it }
            }
        }
        return when {
            changed -> AddResult.ADDED
            alreadyPresent -> AddResult.ALREADY_PRESENT
            else -> AddResult.FAILED
        }
    }

    suspend fun removeSong(id: String, songId: String): Boolean {
        val now = System.currentTimeMillis()
        return mutate { list ->
            val target = list.firstOrNull { it.id == id }
            if (target == null || songId !in target.songIds) {
                null
            } else {
                list.map { if (it.id == id) it.copy(songIds = it.songIds - songId, updatedAt = now) else it }
            }
        }
    }

    /** Mueve una canción dentro de la lista. from/to son índices en la lista de IDs actuales. */
    suspend fun moveSong(id: String, from: Int, to: Int): Boolean {
        if (from == to || from < 0 || to < 0) return false
        val now = System.currentTimeMillis()
        return mutate { list ->
            val target = list.firstOrNull { it.id == id } ?: return@mutate null
            val ids = target.songIds.toMutableList()
            if (from >= ids.size || to >= ids.size) return@mutate null
            val item = ids.removeAt(from)
            ids.add(to, item)
            list.map { if (it.id == id) it.copy(songIds = ids, updatedAt = now) else it }
        }
    }

    suspend fun clearAll() = withContext(Dispatchers.IO) {
        mutex.withLock {
            file.delete()
            temporaryFile.delete()
            backupFile.delete()
            _state.value = PlaylistState(isLoaded = true)
        }
    }

    private suspend fun mutate(block: (List<Playlist>) -> List<Playlist>?): Boolean = withContext(Dispatchers.IO) {
        mutex.withLock {
            if (!loadIfNeeded()) return@withLock false
            val updated = block(_state.value.playlists) ?: return@withLock false
            try {
                write(updated)
                _state.value = PlaylistState(isLoaded = true, playlists = updated)
                true
            } catch (e: IOException) {
                Log.e(TAG, "No se pudieron guardar las listas", e)
                false
            }
        }
    }

    /** Debe llamarse con el Mutex tomado. Devuelve false si no se pudo leer (no se publica estado vacío). */
    private fun loadIfNeeded(): Boolean {
        if (_state.value.isLoaded) return true
        return try {
            val text = if (file.exists()) file.readText() else ""
            val playlists = if (text.isEmpty()) emptyList() else PlaylistCodec.decode(text)
            if (playlists.isEmpty() && text.length > MIN_CORRUPT_LENGTH) {
                // Archivo con contenido ilegible: se conserva una copia antes de que se sobrescriba.
                runCatching { file.copyTo(backupFile, overwrite = true) }
            }
            _state.value = PlaylistState(isLoaded = true, playlists = playlists)
            true
        } catch (e: IOException) {
            Log.e(TAG, "No se pudieron leer las listas", e)
            false
        }
    }

    private fun write(playlists: List<Playlist>) {
        temporaryFile.writeText(PlaylistCodec.encode(playlists))
        if (!temporaryFile.renameTo(file)) {
            file.delete()
            if (!temporaryFile.renameTo(file)) throw IOException("No se pudo reemplazar $FILE_NAME")
        }
    }

    private fun cleanName(name: String): String? {
        val cleaned = name.trim().take(MAX_PLAYLIST_NAME_LENGTH).trim()
        return if (cleaned.isEmpty()) null else cleaned
    }

    private companion object {
        const val TAG = "PlaylistRepository"
        const val FILE_NAME = "playlists.txt"
        const val MIN_CORRUPT_LENGTH = 20
    }
}
