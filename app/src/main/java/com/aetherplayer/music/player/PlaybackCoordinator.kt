package com.aetherplayer.music.player

import com.aetherplayer.music.data.media.QueueStore
import com.aetherplayer.music.data.preferences.UserPreferencesRepository
import com.aetherplayer.music.data.repository.LibraryQueries
import com.aetherplayer.music.data.repository.LibraryState
import com.aetherplayer.music.data.repository.LibraryStatus
import com.aetherplayer.music.data.repository.MusicRepository
import com.aetherplayer.music.util.QueuePlan
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filter
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class PlaybackCoordinator(
    private val scope: CoroutineScope,
    private val player: PlayerController,
    private val preferences: UserPreferencesRepository,
    private val library: MusicRepository,
    private val queueStore: QueueStore
) {
    private var lastSavedId: String? = null
    private var lastSavedPositionMs: Long = -1L

    fun start() {
        scope.launch { trackPlayback() }
        scope.launch { persistQueue() }
        scope.launch { pruneQueue() }
        scope.launch { restoreLastPlayback() }
    }

    fun flush() {
        val id = player.playbackState.value.current?.id ?: return
        scope.launch { savePosition(id) }
    }

    private suspend fun trackPlayback() = coroutineScope {
        var lastRecordedId: String? = null
        var periodicSave: Job? = null
        player.playbackState
            .map { it.current?.id to it.isPlaying }
            .distinctUntilChanged()
            .collect { (id, playing) ->
                periodicSave?.cancel()
                periodicSave = null
                if (id == null) return@collect
                if (playing) {
                    if (id != lastRecordedId) {
                        lastRecordedId = id
                        preferences.recordPlay(id, System.currentTimeMillis())
                    }
                    savePosition(id)
                    periodicSave = launch {
                        while (isActive) {
                            delay(SAVE_INTERVAL_MS)
                            savePosition(id)
                        }
                    }
                } else {
                    savePosition(id)
                }
            }
    }

    private suspend fun savePosition(id: String) {
        val position = player.currentPositionMs()
        if (id == lastSavedId && position == lastSavedPositionMs) return
        lastSavedId = id
        lastSavedPositionMs = position
        preferences.saveLastPlayback(id, position)
    }

    private suspend fun persistQueue() {
        // Sin controlador conectado la cola publicada está vacía y borraría la cola guardada.
        player.connected.first { it }
        player.playbackState
            .map { it.queue }
            .distinctUntilChanged { old, new -> old === new }
            .collectLatest { queue ->
                delay(QUEUE_SAVE_DEBOUNCE_MS)
                val ids = queue.map { it.id }
                withContext(Dispatchers.IO) { queueStore.write(ids) }
            }
    }

    private suspend fun pruneQueue() {
        combine(library.state, player.connected) { state, connected -> state to connected }
            .filter { (state, connected) ->
                connected && state.isSettled && state.status.confirmsContents() && state.unavailableFolders.isEmpty()
            }
            .map { (state, _) -> state }
            .distinctUntilChanged { old, new -> old.songs === new.songs && old.folderUris == new.folderUris }
            .collect { state -> pruneTo(state) }
    }

    private fun pruneTo(state: LibraryState) {
        if (!player.hasQueue()) return
        player.retainOnly(state.songs.mapTo(HashSet(state.songs.size * 2)) { it.id })
    }

    private suspend fun restoreLastPlayback() {
        val settings = preferences.settings.first()
        val last = preferences.lastPlayback.first()
        val lastId = last.songId ?: return
        player.connected.first { it }
        if (player.hasQueue()) return
        val state = library.state.first { it.status != LibraryStatus.UNINITIALIZED }
        if (state.status != LibraryStatus.READY) return

        val savedIds = withContext(Dispatchers.IO) { queueStore.read() }
        val plan = QueuePlan.build(
            items = state.songs,
            idOf = { it.id },
            savedIds = savedIds,
            lastId = lastId
        ) { LibraryQueries.sort(it, settings.sortOrder) }
        if (plan == null || !library.isAccessible(plan.items[plan.index])) {
            preferences.clearLastPlayback()
            return
        }
        if (player.hasQueue()) return
        val position = if (settings.rememberPosition) last.positionMs else 0L
        player.playSongs(plan.items, plan.index, position, play = false)
    }

    private fun LibraryStatus.confirmsContents(): Boolean =
        this == LibraryStatus.READY || this == LibraryStatus.EMPTY || this == LibraryStatus.NO_FOLDER

    private companion object {
        const val SAVE_INTERVAL_MS = 15_000L
        const val QUEUE_SAVE_DEBOUNCE_MS = 1_000L
    }
}
