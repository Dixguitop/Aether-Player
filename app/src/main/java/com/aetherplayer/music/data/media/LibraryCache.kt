package com.aetherplayer.music.data.media

import android.content.Context
import android.net.Uri
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

/**
 * Caché de metadatos en disco. Versión 2: cada pista guarda la carpeta (árbol SAF) de la que procede.
 * Versión 1 (carpeta única a nivel de archivo) se lee y se asigna a esa carpeta.
 */
class LibraryCache(context: Context) {

    private val file = File(context.filesDir, FILE_NAME)
    private val temporaryFile = File(context.filesDir, "$FILE_NAME.tmp")

    /** Devuelve las pistas (por documentId) que pertenecen a alguna de [folderUris]. */
    fun read(folderUris: Collection<String>): Map<String, CachedTrack> {
        if (!file.exists()) return emptyMap()
        return try {
            val root = JSONObject(file.readText())
            val version = root.optInt(KEY_VERSION)
            if (version != VERSION && version != LEGACY_VERSION) {
                emptyMap()
            } else {
                val legacyFolder = root.optString(KEY_FOLDER)
                val wanted = folderUris.toHashSet()
                val array = root.getJSONArray(KEY_TRACKS)
                val tracks = HashMap<String, CachedTrack>(array.length() * 2)
                for (index in 0 until array.length()) {
                    val track = decode(array.getJSONObject(index), legacyFolder)
                    if (track.treeUri in wanted) tracks[track.file.documentId] = track
                }
                tracks
            }
        } catch (e: Exception) {
            emptyMap()
        }
    }

    fun write(tracks: Collection<CachedTrack>) {
        val array = JSONArray()
        for (track in tracks) array.put(encode(track))
        val root = JSONObject()
            .put(KEY_VERSION, VERSION)
            .put(KEY_TRACKS, array)
        temporaryFile.writeText(root.toString())
        if (!temporaryFile.renameTo(file)) {
            file.delete()
            temporaryFile.renameTo(file)
        }
    }

    fun clear() {
        file.delete()
        temporaryFile.delete()
    }

    private fun encode(track: CachedTrack): JSONObject = JSONObject()
        .put("i", track.file.documentId)
        .put("n", track.file.name)
        .put("m", track.file.lastModified)
        .put("s", track.file.size)
        .put("u", track.treeUri)
        .put("t", track.metadata.title)
        .put("a", track.metadata.artist)
        .put("l", track.metadata.album)
        .put("d", track.metadata.durationMs)
        .put("r", track.metadata.albumArtUri?.toString() ?: JSONObject.NULL)

    private fun decode(json: JSONObject, legacyFolder: String): CachedTrack = CachedTrack(
        file = ScannedFile(
            documentId = json.getString("i"),
            name = json.getString("n"),
            lastModified = json.getLong("m"),
            size = json.getLong("s")
        ),
        metadata = TrackMetadata(
            title = json.optString("t"),
            artist = json.optString("a"),
            album = json.optString("l"),
            durationMs = json.optLong("d"),
            albumArtUri = if (json.isNull("r")) null else Uri.parse(json.getString("r"))
        ),
        treeUri = if (json.has("u")) json.getString("u") else legacyFolder
    )

    private companion object {
        const val FILE_NAME = "library_cache.json"
        const val LEGACY_VERSION = 1
        const val VERSION = 2
        const val KEY_VERSION = "version"
        const val KEY_FOLDER = "folder"
        const val KEY_TRACKS = "tracks"
    }
}
