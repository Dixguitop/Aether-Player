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
    val folderUri: String? = null,
    val songs: List<Song> = emptyList(),
    val status: LibraryStatus = LibraryStatus.UNINITIALIZED,
    val isScanning: Boolean = false
) {
    val isSettled: Boolean get() = status != LibraryStatus.UNINITIALIZED && !isScanning
}

class MusicRepository(private val context: Context) {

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

    fun start(scope: CoroutineScope, folderUris: Flow<String?>) {
        scope.launch {
            combine(folderUris.distinctUntilChanged(), rescanRequests) { folder, request -> folder to request }
                .collectLatest { (folder, _) -> refresh(folder) }
        }
    }

    fun requestRescan() {
        rescanRequests.value += 1
    }

    /**
     * Relee la carpeta al volver a primer plano si el último escaneo terminó hace tiempo.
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

    fun releaseAccessExcept(keep: Uri?) {
        for (permission in resolver.persistedUriPermissions) {
            if (permission.uri == keep) continue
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

    suspend fun cachedSongs(folderUri: String): List<Song> = withContext(Dispatchers.IO) {
        val treeUri = Uri.parse(folderUri)
        if (!hasPersistedRead(treeUri)) return@withContext emptyList()
        cache.read(folderUri).values
            .map { toSong(treeUri, it.file, it.metadata) }
            .distinctBy { it.id }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
    }

    suspend fun clearCache() = withContext(Dispatchers.IO) { cache.clear() }

    private suspend fun refresh(folder: String?) = withContext(Dispatchers.IO) {
        if (folder.isNullOrBlank()) {
            _state.value = LibraryState(status = LibraryStatus.NO_FOLDER)
            return@withContext
        }
        val treeUri = Uri.parse(folder)
        if (!hasPersistedRead(treeUri)) {
            _state.value = LibraryState(folderUri = folder, status = LibraryStatus.PERMISSION_LOST)
            return@withContext
        }

        val cached = cache.read(folder)
        val previous = _state.value
        if (previous.folderUri != folder) {
            val cachedSongs = cached.values.map { toSong(treeUri, it.file, it.metadata) }
            _state.value = LibraryState(
                folderUri = folder,
                songs = cachedSongs,
                status = if (cachedSongs.isEmpty()) LibraryStatus.UNINITIALIZED else LibraryStatus.READY,
                isScanning = true
            )
        } else {
            _state.value = previous.copy(isScanning = true)
        }

        val active = currentCoroutineContext()
        try {
            val files = scanner.listAudioFiles(treeUri) { active.ensureActive() }
            val tracks = ArrayList<CachedTrack>(files.size)
            val pending = ArrayList<ScannedFile>()
            for (file in files) {
                val known = cached[file.documentId]
                if (known != null && known.file.lastModified == file.lastModified && known.file.size == file.size) {
                    tracks.add(known)
                } else {
                    pending.add(file)
                }
            }

            if (pending.isNotEmpty()) {
                val provisional = tracks + pending.map { CachedTrack(it, TrackMetadata.EMPTY) }
                publish(folder, treeUri, provisional, scanning = true)
                val resolved = resolveMetadata(treeUri, pending)
                for (file in pending) tracks.add(CachedTrack(file, resolved.getValue(file.documentId)))
            }

            publish(folder, treeUri, tracks, scanning = false)
            lastScanFinishedAt = SystemClock.elapsedRealtime()
            if (pending.isNotEmpty() || tracks.size != cached.size) cache.write(folder, tracks)
        } catch (e: SecurityException) {
            Log.e(TAG, "Permiso perdido sobre la carpeta", e)
            _state.value = LibraryState(folderUri = folder, status = LibraryStatus.PERMISSION_LOST)
        } catch (e: IOException) {
            Log.e(TAG, "Error al escanear", e)
            _state.value = LibraryState(folderUri = folder, status = LibraryStatus.ERROR)
        } catch (e: IllegalArgumentException) {
            Log.e(TAG, "Carpeta no válida", e)
            _state.value = LibraryState(folderUri = folder, status = LibraryStatus.ERROR)
        }
    }

    private fun publish(folder: String, treeUri: Uri, tracks: List<CachedTrack>, scanning: Boolean) {
        val songs = tracks
            .map { toSong(treeUri, it.file, it.metadata) }
            .distinctBy { it.id }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.displayTitle })
        _state.value = LibraryState(
            folderUri = folder,
            songs = songs,
            status = if (songs.isEmpty() && scanning) LibraryStatus.UNINITIALIZED
            else if (songs.isEmpty()) LibraryStatus.EMPTY
            else LibraryStatus.READY,
            isScanning = scanning
        )
    }

    private suspend fun resolveMetadata(
        treeUri: Uri,
        pending: List<ScannedFile>
    ): Map<String, TrackMetadata> = coroutineScope {
        val index = mediaStoreIndex.load()
        val gate = Semaphore(METADATA_PARALLELISM)
        pending.map { file ->
            async(Dispatchers.IO) {
                gate.withPermit {
                    val fromStore = MediaKeys.fromDocumentId(file.documentId)?.let { index[it] }
                    val metadata = fromStore
                        ?: embeddedReader.read(DocumentsContract.buildDocumentUriUsingTree(treeUri, file.documentId))
                        ?: TrackMetadata.EMPTY
                    file.documentId to metadata
                }
            }
        }.awaitAll().toMap()
    }

    private fun toSong(treeUri: Uri, file: ScannedFile, metadata: TrackMetadata): Song = Song(
        id = StableId.forDocument(file.documentId),
        documentId = file.documentId,
        title = metadata.title,
        artist = metadata.artist,
        album = metadata.album,
        durationMs = metadata.durationMs,
        uri = DocumentsContract.buildDocumentUriUsingTree(treeUri, file.documentId),
        albumArtUri = metadata.albumArtUri,
        fileName = file.name,
        dateAdded = file.lastModified,
        size = file.size
    )

    private fun hasPersistedRead(treeUri: Uri): Boolean =
        resolver.persistedUriPermissions.any { it.uri == treeUri && it.isReadPermission }

    private companion object {
        const val TAG = "MusicRepository"
        const val METADATA_PARALLELISM = 4
        const val STALE_AFTER_MS = 120_000L
    }
}
