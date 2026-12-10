package com.aetherplayer.music.ui.components

import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import com.aetherplayer.music.data.model.Song

fun LazyListScope.songItems(
    songs: List<Song>,
    keyPrefix: String,
    currentSongId: String?,
    favoriteIds: Set<String>,
    onPlay: (Int) -> Unit,
    onToggleFavorite: (Song) -> Unit,
    onPlayNext: (Song) -> Unit,
    onAddToQueue: (Song) -> Unit,
    supportingText: ((Int, Song) -> String)? = null,
    onRemove: ((Song) -> Unit)? = null
) {
    itemsIndexed(songs, key = { _, song -> "$keyPrefix:${song.id}" }) { index, song ->
        if (supportingText != null) {
            SongItem(
                song = song,
                isPlaying = currentSongId == song.id,
                isFavorite = song.id in favoriteIds,
                onClick = { onPlay(index) },
                onToggleFavorite = { onToggleFavorite(song) },
                onPlayNext = { onPlayNext(song) },
                onAddToQueue = { onAddToQueue(song) },
                supportingText = supportingText(index, song),
                onRemoveFromList = onRemove?.let { remove -> { remove(song) } }
            )
        } else {
            SongItem(
                song = song,
                isPlaying = currentSongId == song.id,
                isFavorite = song.id in favoriteIds,
                onClick = { onPlay(index) },
                onToggleFavorite = { onToggleFavorite(song) },
                onPlayNext = { onPlayNext(song) },
                onAddToQueue = { onAddToQueue(song) },
                onRemoveFromList = onRemove?.let { remove -> { remove(song) } }
            )
        }
    }
}
