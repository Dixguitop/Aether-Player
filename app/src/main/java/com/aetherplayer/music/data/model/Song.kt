package com.aetherplayer.music.data.model

import android.net.Uri
import com.aetherplayer.music.util.TimeFormat

data class Song(
    val id: String,
    val documentId: String,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val uri: Uri,
    val albumArtUri: Uri?,
    val fileName: String,
    val dateAdded: Long,
    val size: Long
) {
    val displayTitle: String = title.ifBlank { fileName.substringBeforeLast('.') }
    val displayArtist: String get() = if (artist.isBlank()) UnknownLabels.artist else artist
    val displayAlbum: String get() = if (album.isBlank()) UnknownLabels.album else album
    val durationLabel: String = TimeFormat.duration(durationMs)

    val searchKey: String by lazy(LazyThreadSafetyMode.PUBLICATION) {
        "$displayTitle\n$displayArtist\n$displayAlbum".lowercase()
    }
}

data class Album(
    val name: String,
    val artist: String,
    val albumArtUri: Uri?,
    val songs: List<Song>
) {
    val key: String = "$name\u0000$artist"
    val songCount: Int get() = songs.size
}

data class Artist(
    val name: String,
    val albumCount: Int,
    val songs: List<Song>
) {
    val songCount: Int get() = songs.size
}

data class HistoryItem(
    val song: Song,
    val playedAt: Long
)
