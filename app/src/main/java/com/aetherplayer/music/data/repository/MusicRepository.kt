package com.aetherplayer.music.data.repository

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.SystemClock
import android.provider.DocumentsContract
import android.util.Log
import com.aetherplayer.music.data.media.CachedTrack
import com.aetherplayer.music.data.media.DocumentTreeScanner
import com.aetherplayer.music.data.media.EmbeddedMetadataReader
import com.aetherplayer.music.data.media.LibraryCache
import com.aetherplayer.music.data.media.MediaStoreIndex
import com.aetherplayer.music.data.media.ScannedFile
import com.aetherplayer.music.data.media.TrackMetadata
import com.aetherplayer.music.data.model.Song
import com.aetherplayer.music.util.MediaKeys
import com.aetherplayer.music.util.StableId
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.IOException

enum class LibraryStatus { UNINITIALIZED, NO_FOLDER, READY, EMPTY, PERMISSION_LOST, ERROR }

data class LibraryState(
    val folderUris: List<String> = emptyList(),
    val songs: List<Song> = emptyList(),
    val status: LibraryStatus = LibraryStatus.UNINITIALIZED,
    val isScanning: Boolean = false,
    /** Carpetas configuradas que ahora mismo no se pudieron leer (sin permiso o con error). */
    val unavailableFolders: List<String> = emptyList()
) {
    val isSettled: Boolean get() = status != LibraryStatus.UNINITIALIZED && !isScanning
}

class MusicRepository(private val context: Context) {

    private class ScannedItem(val treeUri: String, val file: ScannedFile)

    private val resolver = context.contentResolver
    private val scanner = DocumentTreeScanner(resolver)
    private val mediaStoreIndex = MediaStoreIndex(context)
    private val embeddedReader = EmbeddedMetadataReader(context)
    private val cache = LibraryCache(context)

    private val _state = MutableStateFlow(LibraryState())
    val state: StateFlow<LibraryState> = _state.asStateFlow()

    private val rescanRequests = MutableStateFlow(0)

    @Volatile
    private var lastScanFinishedAt = -STALE_AFTER_MS

    fun start(scope: CoroutineScope, folderUris: Flow<List<String>>) {
        scope.launch {
            combine(folderUris.distinctUntilChanged(), rescanRequests) { folders, request -> folders to request }
                .collectLatest { (folders, _) -> refresh(folders) }
        }
    }

    fun requestRescan() {
        rescanRequests.value += 1
    }

    /**
     * Relee las carpetas al volver a primer plano si el último escaneo terminó hace tiempo.
     * El escaneo es incremental: solo se releen los metadatos de archivos nuevos o modificados.
     */
    fun rescanIfStale() {
        val current = _state.value
        val canScan = current.status == LibraryStatus.READY ||
            current.status == LibraryStatus.EMPTY ||
            current.status == LibraryStatus.ERROR
        if (!canScan || current.isScanning) return
        if (SystemClock.elapsedRealtime() - lastScanFinishedAt < STALE_AFTER_MS) return
        requestRescan()
    }

    fun takeFolderAccess(uri: Uri): Boolean = try {
        resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
        true
    } catch (e: SecurityException) {
        Log.w(TAG, "No se pudo conservar el permiso de $uri", e)
        false
    }

    fun releaseAccessExcept(keep: Set<Uri>) {
        for (permission in resolver.persistedUriPermissions) {
            if (permission.uri in keep) continue
            try {
                resolver.releasePersistableUriPermission(permission.uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (e: SecurityException) {
                Log.w(TAG, "No se pudo liberar el permiso de ${permission.uri}", e)
            }
        }
    }

    suspend fun countAudioFiles(folderUri: String): Int = withContext(Dispatchers.IO) {
        val active = currentCoroutineContext()
        try {
            scanner.listAudioFiles(Uri.parse(folderUri)) { active.ensureActive() }.size
        } catch (e: IOException) {
            0
        } catch (e: SecurityException) {
            0
        }
    }

    suspend fun isAccessible(song: Song): Boolean = withContext(Dispatchers.IO) {
        try {
            resolver.query(song.uri, arrayOf(DocumentsContract.Document.COLUMN_DOCUMENT_ID), null, null, null)
                ?.use { it.count > 0 } == true
        } catch (e: Exception) {
            false
        }
    }

    /** Canciones de la caché en disco para las carpetas con permiso vigente (sin escanear). */
    suspend fun cachedSongs(folderUris: List<String>): List<Song> = withContext(Dispatchers.IO) {
        val accessible = folderUris.filter { hasPersistedRead(Uri.parse(it)) }
        if (accessible.isEmpty()) return@withContext emptyList<Song>()
        cache.read(accessible).values
            .map { toSong(it) }
            .distinctBy { it.id }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) { cache.clear() }

    private suspend fun refresh(folders: List<String>): Unit = withContext(Dispatchers.IO) {
        if (folders.isEmpty()) {
            _state.value = LibraryState(status = LibraryStatus.NO_FOLDER)
            return@withContext
        }

        val unavailable = ArrayList<String>()
        val accessible = ArrayList<String>()
        for (folder in folders) {
            if (hasPersistedRead(Uri.parse(folder))) accessible.add(folder) else unavailable.add(folder)
        }
        if (accessible.isEmpty()) {
            _state.value = LibraryState(
                folderUris = folders,
                status = LibraryStatus.PERMISSION_LOST,
                unavailableFolders = unavailable.toList()
            )
            return@withContext
        }

        val cached = cache.read(accessible)
        val previous = _state.value
        val folderSetChanged = previous.folderUris != folders
        if (folderSetChanged) {
            val cachedSongs = cached.values.map { toSong(it) }
            _state.value = LibraryState(
                folderUris = folders,
                songs = cachedSongs,
                status = if (cachedSongs.isEmpty()) LibraryStatus.UNINITIALIZED else LibraryStatus.READY,
                isScanning = true,
                unavailableFolders = unavailable.toList()
            )
        } else {
            _state.value = previous.copy(isScanning = true, unavailableFolders = unavailable.toList())
        }
        val rewriteCache = folderSetChanged && previous.folderUris.isNotEmpty()

        val active = currentCoroutineContext()
        try {
            val found = ArrayList<ScannedItem>()
            val seen = HashSet<String>()
            var scannedAny = false
            var permissionFailures = 0
            for (folder in accessible) {
                try {
                    val files = scanner.listAudioFiles(Uri.parse(folder)) { active.ensureActive() }
                    for (file in files) {
                        if (seen.add(file.documentId)) found.add(ScannedItem(folder, file))
                    }
                    scannedAny = true
                } catch (e: SecurityException) {
                    Log.e(TAG, "Permiso perdido sobre $folder", e)
                    permissionFailures++
                    unavailable.add(folder)
                } catch (e: IOException) {
                    Log.e(TAG, "Error al escanear $folder", e)
                    unavailable.add(folder)
                } catch (e: IllegalArgumentException) {
                    Log.e(TAG, "Carpeta no válida: $folder", e)
                    unavailable.add(folder)
                }
            }
            if (!scannedAny) {
                _state.value = LibraryState(
                    folderUris = folders,
                    status = if (permissionFailures == accessible.size) LibraryStatus.PERMISSION_LOST else LibraryStatus.ERROR,
                    unavailableFolders = unavailable.toList()
                )
                return@withContext
            }

            val tracks = ArrayList<CachedTrack>(found.size)
            val pending = ArrayList<ScannedItem>()
            for (item in found) {
                val known = cached[item.file.documentId]
                if (known != null && known.file.lastModified == item.file.lastModified && known.file.size == item.file.size) {
                    tracks.add(if (known.treeUri == item.treeUri) known else known.copy(treeUri = item.treeUri))
                } else {
                    pending.add(item)
                }
            }

            if (pending.isNotEmpty()) {
                val provisional = tracks + pending.map { CachedTrack(it.file, TrackMetadata.EMPTY, it.treeUri) }
                publish(folders, unavailable, provisional, scanning = true)
                val resolved = resolveMetadata(pending)
                for (item in pending) {
                    tracks.add(CachedTrack(item.file, resolved.getValue(item.file.documentId), item.treeUri))
                }
            }

            publish(folders, unavailable, tracks, scanning = false)
            lastScanFinishedAt = SystemClock.elapsedRealtime()
            if (pending.isNotEmpty() || tracks.size != cached.size || rewriteCache) cache.write(tracks)
        } catch (e: SecurityException) {
            Log.e(TAG, "Permiso perdido sobre la carpeta", e)
            _state.value = LibraryState(
                folderUris = folders,
                status = LibraryStatus.PERMISSION_LOST,
                unavailableFolders = unavailable.toList()
            )
        } catch (e: IOException) {
            Log.e(TAG, "Error al escanear", e)
            _state.value = LibraryState(
                folderUris = folders,
                status = LibraryStatus.ERROR,
                unavailableFolders = unavailable.toList()
            )
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Carpeta no válida", e)
            _state.value = LibraryState(
                folderUris = folders,
                status = LibraryStatus.ERROR,
                unavailableFolders = unavailable.toList()
            )
        }
    }

    private fun publish(folders: List<String>, unavailable: List<String>, tracks: List<CachedTrack>, scanning: Boolean) {
        val songs = tracks
            .map { toSong(it) }
            .distinctBy { it.id }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
        _state.value = LibraryState(
            folderUris = folders,
            songs = songs,
            status = if (songs.isEmpty() && scanning) LibraryStatus.UNINITIALIZED
            else if (songs.isEmpty()) LibraryStatus.EMPTY
            else LibraryStatus.READY,
            isScanning = scanning,
            unavailableFolders = unavailable.toList()
        )
    }

    private suspend fun resolveMetadata(pending: List<ScannedItem>): Map<String, TrackMetadata> = coroutineScope {
        val index = mediaStoreIndex.load()
        val gate = Semaphore(METADATA_PARALLELISM)
        pending.map { item ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    val fromStore = MediaKeys.fromDocumentId(item.file.documentId)?.let { index[it] }
                    val metadata = fromStore
                        ?: embeddedReader.read(
                            DocumentsContract.buildDocumentUriUsingTree(Uri.parse(item.treeUri), item.file.documentId)
                        )
                        ?: TrackMetadata.EMPTY
                    item.file.documentId to metadata
                }
            }
        }.awaitAll().toMap()
    }

    private fun toSong(track: CachedTrack): Song = Song(
        id = StableId.forDocument(track.file.documentId),
        documentId = track.file.documentId,
        title = track.metadata.title,
        artist = track.metadata.artist,
        album = track.metadata.album,
        durationMs = track.metadata.durationMs,
        uri = DocumentsContract.buildDocumentUriUsingTree(Uri.parse(track.treeUri), track.file.documentId),
        albumArtUri = track.metadata.albumArtUri,
        fileName = track.file.name,
        dateAdded = track.file.lastModified,
        size = track.file.size
    )

    private fun hasPersistedRead(treeUri: Uri): Boolean =
        resolver.persistedUriPermissions.any { it.uri == treeUri && it.isReadPermission }

    private companion object {
        const val TAG = "MusicRepository"
        const val METADATA_PARALLELISM = 4
        const val STALE_AFTER_MS = 120_000L
    }
}
