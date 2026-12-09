package com.aetherplayer.music.data.model

import android.net.Uri

data class Song(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val albumArtUri: Uri?,
    val path: String,
    val dateAdded: Long = 0L,
    val size: Long = 0L
) {
    val displayTitle: String
        get() = title.ifBlank { path.substringAfterLast('/').substringBeforeLast('.') }

    val displayArtist: String
        get() = artist.ifBlank { "Artista desconocido" }

    val displayAlbum: String
        get() = album.ifBlank { "Álbum desconocido" }

    fun formatDuration(): String {
        val totalSeconds = (durationMs / 1000).toInt()
        val minutes = totalSeconds / 60
        val seconds = totalSeconds % 60
        return "%d:%02d".format(minutes, seconds)
    }
}

data class Album(
    val name: String,
    val artist: String,
    val songCount: Int,
    val albumArtUri: Uri?
)

data class Artist(
    val name: String,
    val songCount: Int,
    val albumCount: Int
)

data class FolderInfo(
    val name: String,
    val path: String,
    val songCount: Int
)
