package com.aetherplayer.music.data.repository

import android.content.ContentUris
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import android.util.Log
import com.aetherplayer.music.data.model.Album
import com.aetherplayer.music.data.model.Artist
import com.aetherplayer.music.data.model.Song
import com.aetherplayer.music.data.preferences.SortOrder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext

class MusicRepository(private val context: Context) {

    private val _songs = MutableStateFlow<List<Song>>(emptyList())
    val songs: StateFlow<List<Song>> = _songs.asStateFlow()

    private val _isScanning = MutableStateFlow(false)
    val isScanning: StateFlow<Boolean> = _isScanning.asStateFlow()

    private val _scanError = MutableStateFlow<String?>(null)
    val scanError: StateFlow<String?> = _scanError.asStateFlow()

    suspend fun scanLibrary(folderUriString: String? = null) = withContext(Dispatchers.IO) {
        _isScanning.value = true
        _scanError.value = null
        try {
            val result = queryMediaStore()
            _songs.value = result
            Log.d(TAG, "Escaneo completado: ${result.size} canciones encontradas")
        } catch (e: Exception) {
            Log.e(TAG, "Error al escanear biblioteca", e)
            _scanError.value = e.message ?: "Error desconocido al escanear"
            _songs.value = emptyList()
        } finally {
            _isScanning.value = false
        }
    }

    private fun queryMediaStore(): List<Song> {
        val songs = mutableListOf<Song>()
        val collection = MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)

        val projection = arrayOf(
            MediaStore.Audio.Media._ID,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.DATA,
            MediaStore.Audio.Media.ALBUM_ID,
            MediaStore.Audio.Media.DATE_ADDED,
            MediaStore.Audio.Media.SIZE,
            MediaStore.Audio.Media.IS_MUSIC
        )

        val selection = "${MediaStore.Audio.Media.IS_MUSIC} != 0 AND ${MediaStore.Audio.Media.DURATION} > 0"
        val sortOrder = "${MediaStore.Audio.Media.TITLE} ASC"

        context.contentResolver.query(
            collection,
            projection,
            selection,
            null,
            sortOrder
        )?.use { cursor ->
            val idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
            val titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
            val artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
            val albumCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
            val durationCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
            val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            val albumIdCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
            val dateAddedCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_ADDED)
            val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)

            while (cursor.moveToNext()) {
                val id = cursor.getLong(idCol)
                val title = cursor.getString(titleCol) ?: ""
                val artist = cursor.getString(artistCol) ?: ""
                val album = cursor.getString(albumCol) ?: ""
                val duration = cursor.getLong(durationCol)
                val path = cursor.getString(dataCol) ?: ""
                val albumId = cursor.getLong(albumIdCol)
                val dateAdded = cursor.getLong(dateAddedCol)
                val size = cursor.getLong(sizeCol)

                val contentUri = ContentUris.withAppendedId(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    id
                )

                val albumArtUri = ContentUris.withAppendedId(
                    Uri.parse("content://media/external/audio/albumart"),
                    albumId
                )

                songs.add(
                    Song(
                        id = id,
                        title = title,
                        artist = artist,
                        album = album,
                        durationMs = duration,
                        uri = contentUri,
                        albumArtUri = albumArtUri,
                        path = path,
                        dateAdded = dateAdded,
                        size = size
                    )
                )
            }
        }
        return songs
    }

    fun getSortedSongs(order: SortOrder): List<Song> {
        return when (order) {
            SortOrder.TITLE -> _songs.value.sortedBy { it.displayTitle.lowercase() }
            SortOrder.ARTIST -> _songs.value.sortedBy { it.displayArtist.lowercase() }
            SortOrder.ALBUM -> _songs.value.sortedBy { it.displayAlbum.lowercase() }
            SortOrder.DURATION -> _songs.value.sortedBy { it.durationMs }
            SortOrder.DATE_ADDED -> _songs.value.sortedByDescending { it.dateAdded }
        }
    }

    fun getAlbums(): List<Album> {
        return _songs.value
            .groupBy { it.displayAlbum to it.displayArtist }
            .map { (key, list) ->
                Album(
                    name = key.first,
                    artist = key.second,
                    songCount = list.size,
                    albumArtUri = list.firstOrNull()?.albumArtUri
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun getArtists(): List<Artist> {
        return _songs.value
            .groupBy { it.displayArtist }
            .map { (name, list) ->
                Artist(
                    name = name,
                    songCount = list.size,
                    albumCount = list.map { it.displayAlbum }.distinct().size
                )
            }
            .sortedBy { it.name.lowercase() }
    }

    fun search(query: String): List<Song> {
        if (query.isBlank()) return emptyList()
        val lower = query.lowercase()
        return _songs.value.filter {
            it.displayTitle.lowercase().contains(lower) ||
            it.displayArtist.lowercase().contains(lower) ||
            it.displayAlbum.lowercase().contains(lower)
        }
    }

    fun getSongById(id: Long): Song? = _songs.value.find { it.id == id }

    companion object {
        private const val TAG = "MusicRepository"
    }
}
