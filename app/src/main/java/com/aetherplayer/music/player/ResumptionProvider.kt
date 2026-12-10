package com.aetherplayer.music.player

import androidx.media3.session.MediaSession
import com.aetherplayer.music.data.media.QueueStore
import com.aetherplayer.music.data.preferences.UserPreferencesRepository
import com.aetherplayer.music.data.repository.LibraryQueries
import com.aetherplayer.music.data.repository.MusicRepository
import com.aetherplayer.music.util.QueuePlan
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext

/**
 * Reconstruye la última cola cuando el sistema pide reanudar (botón multimedia con la app cerrada).
 * Lee la caché de biblioteca en disco: no depende de que la UI ni el escaneo estén activos.
 */
class ResumptionProvider(
    private val preferences: UserPreferencesRepository,
    private val library: MusicRepository,
    private val queueStore: QueueStore
) {
    suspend fun load(): MediaSession.MediaItemsWithStartPosition? {
        val settings = preferences.settings.first()
        val last = preferences.lastPlayback.first()
        val lastId = last.songId ?: return null
        val folders = settings.musicFolderUris
        if (folders.isEmpty()) return null

        val songs = library.cachedSongs(folders)
        if (songs.isEmpty()) return null
        val savedIds = withContext(Dispatchers.IO) { queueStore.read() }
        val plan = QueuePlan.build(
            items = songs,
            idOf = { it.id },
            savedIds = savedIds,
            lastId = lastId
        ) { LibraryQueries.sort(it, settings.sortOrder) } ?: return null
        if (!library.isAccessible(plan.items[plan.index])) return null

        val position = if (settings.rememberPosition) last.positionMs else 0L
        return MediaSession.MediaItemsWithStartPosition(
            plan.items.map(MediaItemFactory::from),
            plan.index,
            position
        )
    }
}
