package com.aetherplayer.music.data.repository

import com.aetherplayer.music.data.model.Album
import com.aetherplayer.music.data.model.Artist
import com.aetherplayer.music.data.model.Song
import com.aetherplayer.music.data.preferences.SortOrder

object LibraryQueries {

    fun sort(songs: List<Song>, order: SortOrder): List<Song> = when (order) {
        SortOrder.TITLE -> songs.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
        SortOrder.ARTIST -> songs.sortedWith(
            compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.displayArtist }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle }
        )
        SortOrder.ALBUM -> songs.sortedWith(
            compareBy<Song, String>(String.CASE_INSENSITIVE_ORDER) { it.displayAlbum }
                .thenBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle }
        )
        SortOrder.DURATION -> songs.sortedBy { it.durationMs }
        SortOrder.DATE_ADDED -> songs.sortedByDescending { it.dateAdded }
    }

    fun albums(sortedSongs: List<Song>): List<Album> =
        sortedSongs
            .groupBy { it.displayAlbum to it.displayArtist }
            .map { (key, list) ->
                Album(
                    name = key.first,
                    artist = key.second,
                    albumArtUri = list.firstNotNullOfOrNull { it.albumArtUri },
                    songs = list
                )
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

    fun artists(sortedSongs: List<Song>): List<Artist> =
        sortedSongs
            .groupBy { it.displayArtist }
            .map { (name, list) ->
                Artist(name = name, albumCount = list.mapTo(HashSet()) { it.displayAlbum }.size, songs = list)
            }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })

    fun search(songs: List<Song>, query: String): List<Song> {
        val needle = query.trim().lowercase()
        if (needle.isEmpty()) return emptyList()
        return songs.filter { it.searchKey.contains(needle) }
    }
}
