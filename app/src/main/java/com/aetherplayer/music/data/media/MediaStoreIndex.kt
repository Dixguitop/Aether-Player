package com.aetherplayer.music.data.media

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.core.content.ContextCompat
import com.aetherplayer.music.util.MediaKeys

class MediaStoreIndex(private val context: Context) {

    fun load(): Map<String, TrackMetadata> {
        if (!hasAudioPermission()) return emptyMap()
        val collection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val index = HashMap<String, TrackMetadata>()
        try {
            context.contentResolver.query(collection, projection(), null, null, null)?.use { cursor ->
                val nameColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                val titleColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                val artistColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                val albumColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                val durationColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                val albumIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM_ID)
                val locationColumns = locationColumns(cursor)
                while (cursor.moveToNext()) {
                    val displayName = cursor.getString(nameColumn) ?: continue
                    val key = locationColumns.keyFor(cursor, displayName) ?: continue
                    val albumId = cursor.getLong(albumIdColumn)
                    index[key] = TrackMetadata(
                        title = cursor.getString(titleColumn).cleaned(),
                        artist = cursor.getString(artistColumn).cleaned(),
                        album = cursor.getString(albumColumn).cleaned(),
                        durationMs = cursor.getLong(durationColumn).coerceAtLeast(0L),
                        albumArtUri = if (albumId > 0) ContentUris.withAppendedId(ALBUM_ART_URI, albumId) else null
                    )
                }
            }
        } catch (e: Exception) {
            Log.w(TAG, "No se pudo leer MediaStore", e)
        }
        return index
    }

    private fun hasAudioPermission(): Boolean {
        val permission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            Manifest.permission.READ_MEDIA_AUDIO
        } else {
            Manifest.permission.READ_EXTERNAL_STORAGE
        }
        return ContextCompat.checkSelfPermission(context, permission) == PackageManager.PERMISSION_GRANTED
    }

    @Suppress("DEPRECATION")
    private fun projection(): Array<String> {
        val base = arrayOf(
            MediaStore.Audio.Media.DISPLAY_NAME,
            MediaStore.Audio.Media.TITLE,
            MediaStore.Audio.Media.ARTIST,
            MediaStore.Audio.Media.ALBUM,
            MediaStore.Audio.Media.DURATION,
            MediaStore.Audio.Media.ALBUM_ID
        )
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            base + arrayOf(MediaStore.MediaColumns.RELATIVE_PATH, MediaStore.MediaColumns.VOLUME_NAME)
        } else {
            base + arrayOf(MediaStore.Audio.Media.DATA)
        }
    }

    @Suppress("DEPRECATION")
    private fun locationColumns(cursor: android.database.Cursor): LocationColumns =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            LocationColumns(
                relativePath = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.RELATIVE_PATH),
                volumeName = cursor.getColumnIndexOrThrow(MediaStore.MediaColumns.VOLUME_NAME),
                data = -1
            )
        } else {
            LocationColumns(
                relativePath = -1,
                volumeName = -1,
                data = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATA)
            )
        }

    private class LocationColumns(val relativePath: Int, val volumeName: Int, val data: Int) {
        fun keyFor(cursor: android.database.Cursor, displayName: String): String? =
            if (data >= 0) {
                MediaKeys.fromDataPath(cursor.getString(data))
            } else {
                MediaKeys.fromMediaStore(cursor.getString(volumeName), cursor.getString(relativePath), displayName)
            }
    }

    private fun String?.cleaned(): String =
        if (this == null || isBlank() || this == UNKNOWN_VALUE) "" else this

    private companion object {
        const val TAG = "MediaStoreIndex"
        const val UNKNOWN_VALUE = "<unknown>"
        val ALBUM_ART_URI: Uri = Uri.parse("content://media/external/audio/albumart")
    }
}
