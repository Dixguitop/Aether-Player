package com.aetherplayer.music.player

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.aetherplayer.music.data.model.Song

object MediaItemFactory {

    fun from(song: Song): MediaItem = MediaItem.Builder()
        .setMediaId(song.id)
        .setUri(song.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(song.displayTitle)
                .setArtist(song.displayArtist)
                .setAlbumTitle(song.displayAlbum)
                .setArtworkUri(song.albumArtUri)
                .build()
        )
        .build()
}
