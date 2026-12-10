package com.aetherplayer.music.data.model

const val MAX_PLAYLIST_NAME_LENGTH = 60

/** Lista guardada: solo IDs estables de canciones; las canciones se resuelven contra la biblioteca. */
data class Playlist(
    val id: String,
    val name: String,
    val songIds: List<String>,
    val createdAt: Long,
    val updatedAt: Long
)

/** Lista junto a sus canciones disponibles ahora mismo (las que no están en la biblioteca se omiten). */
data class PlaylistView(
    val playlist: Playlist,
    val songs: List<Song>
) {
    val id: String get() = playlist.id
    val name: String get() = playlist.name
    val missingCount: Int get() = playlist.songIds.size - songs.size
}
