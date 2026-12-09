package com.aetherplayer.music.data.media

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Log

class EmbeddedMetadataReader(private val context: Context) {

    fun read(uri: Uri): TrackMetadata? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, uri)
            TrackMetadata(
                title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE).orEmpty(),
                artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST).orEmpty(),
                album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM).orEmpty(),
                durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L,
                albumArtUri = null
            )
        } catch (e: Exception) {
            Log.w(TAG, "No se pudieron leer los metadatos de $uri", e)
            null
        } finally {
            retriever.release()
        }
    }

    private companion object {
        const val TAG = "EmbeddedMetadataReader"
    }
}
