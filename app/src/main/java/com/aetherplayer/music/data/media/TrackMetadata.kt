package com.aetherplayer.music.data.media

import android.net.Uri

data class TrackMetadata(
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val albumArtUri: Uri?
) {
    companion object {
        val EMPTY = TrackMetadata("", "", "", 0L, null)
    }
}

data class ScannedFile(
    val documentId: String,
    val name: String,
    val lastModified: Long,
    val size: Long
)

data class CachedTrack(
    val file: ScannedFile,
    val metadata: TrackMetadata,
    val treeUri: String
)
