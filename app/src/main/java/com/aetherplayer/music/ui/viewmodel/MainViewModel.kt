package com.aetherplayer.music.ui.viewmodel

import android.net.Uri
import android.os.SystemClock
import androidx.annotation.StringRes
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aetherplayer.music.AetherApp
import com.aetherplayer.music.R
import com.aetherplayer.music.data.media.QueueStore
import com.aetherplayer.music.data.model.Album
import com.aetherplayer.music.data.model.Artist
import com.aetherplayer.music.data.model.HistoryItem
import com.aetherplayer.music.data.model.PlaylistView
import com.aetherplayer.music.data.model.Song
import com.aetherplayer.music.data.preferences.AccentColor
import com.aetherplayer.music.data.preferences.AppSettings
import com.aetherplayer.music.data.preferences.SortOrder
import com.aetherplayer.music.data.preferences.ThemeMode
import com.aetherplayer.music.data.preferences.UserPreferencesRepository
import com.aetherplayer.music.data.repository.AddResult
import com.aetherplayer.music.data.repository.LibraryQueries
import com.aetherplayer.music.data.repository.LibraryState
import com.aetherplayer.music.data.repository.MusicRepository
import com.aetherplayer.music.data.repository.PlaylistRepository
import com.aetherplayer.music.player.PlaybackState
import com.aetherplayer.music.player.PlayerController
import com.aetherplayer.music.player.PositionState
import com.aetherplayer.music.player.SleepTimer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class)
class MainViewModel(
    private val preferences: UserPreferencesRepository,
    private val library: MusicRepository,
    private val player: PlayerController,
    private val sleepTimer: SleepTimer,
    private val queueStore: QueueStore,
    private val playlistRepository: PlaylistRepository
) : ViewModel() {

    val settings: StateFlow<AppSettings> = preferences.settings
        .stateIn(viewModelScope, SharingStarted.Eagerly, AppSettings())

    val libraryState: StateFlow<LibraryState> = library.state

    private val librarySongs: Flow<List<Song>> = library.state
        .map { it.songs }
        .distinctUntilChanged { old, new -> old === new }

    private val sortOrder: Flow<SortOrder> = settings.map { it.sortOrder }.distinctUntilChanged()

    val sortedSongs: StateFlow<List<Song>> = combine(librarySongs, sortOrder) { songs, order ->
        LibraryQueries.sort(songs, order)
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val recentlyAdded: StateFlow<List<Song>> = librarySongs
        .map { songs -> songs.sortedByDescending { it.dateAdded }.take(RECENT_LIMIT) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val albums: StateFlow<List<Album>> = sortedSongs
        .map { LibraryQueries.albums(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val artists: StateFlow<List<Artist>> = sortedSongs
        .map { LibraryQueries.artists(it) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val favoriteIds: StateFlow<Set<String>> = preferences.favoriteIds
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptySet())

    val favoriteSongs: StateFlow<List<Song>> = combine(sortedSongs, preferences.favoriteIds) { songs, ids ->
        songs.filter { it.id in ids }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val songsById: Flow<Map<String, Song>> = librarySongs.map { songs -> songs.associateBy { it.id } }

    val history: StateFlow<List<HistoryItem>> = combine(songsById, preferences.history) { byId, records ->
        records.mapNotNull { record -> byId[record.songId]?.let { HistoryItem(it, record.playedAt) } }
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val playlistViews: StateFlow<List<PlaylistView>> = combine(playlistRepository.state, songsById) { state, byId ->
        state.playlists
            .map { playlist -> PlaylistView(playlist, playlist.songIds.mapNotNull { byId[it] }) }
            .sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER) { it.name })
    }.flowOn(Dispatchers.Default).stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Song>> = combine(
        librarySongs,
        _searchQuery.debounce(SEARCH_DEBOUNCE_MS).distinctUntilChanged()
    ) { songs, query -> LibraryQueries.search(songs, query) }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    val playback: StateFlow<PlaybackState> = player.playbackState
    val position: StateFlow<PositionState> = player.positionState

    val currentSongId: StateFlow<String?> = player.playbackState
        .map { it.current?.id }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), null)

    val hasCurrentSong: StateFlow<Boolean> = currentSongId
        .map { it != null }
        .distinctUntilChanged()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), false)

    val sleepRemainingMs: StateFlow<Long> = sleepTimer.endAtElapsedMs
        .flatMapLatest { endAt ->
            if (endAt == null) {
                flowOf(0L)
            } else {
                flow {
                    while (true) {
                        val remaining = (endAt - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                        emit(remaining)
                        if (remaining == 0L) break
                        delay(SLEEP_TICK_MS)
                    }
                }
            }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), 0L)

    private val _messages = MutableSharedFlow<Int>(extraBufferCapacity = MESSAGE_BUFFER)
    val messages: SharedFlow<Int> = _messages.asSharedFlow()

    init {
        viewModelScope.launch {
            player.playbackErrors.collect { _messages.tryEmit(R.string.player_error) }
        }
    }

    fun onFolderPicked(uri: Uri) {
        library.takeFolderAccess(uri)
        viewModelScope.launch {
            val current = settings.value.musicFolderUris
            if (uri.toString() in current) {
                library.requestRescan()
            } else {
                preferences.addMusicFolder(uri.toString())
            }
            library.releaseAccessExcept((current + uri.toString()).map { Uri.parse(it) }.toSet())
        }
    }

    fun removeFolder(folderUri: String) {
        viewModelScope.launch {
            preferences.removeMusicFolder(folderUri)
            val remaining = settings.value.musicFolderUris - folderUri
            library.releaseAccessExcept(remaining.map { Uri.parse(it) }.toSet())
        }
    }

    fun takeFolderAccess(uri: Uri): Boolean = library.takeFolderAccess(uri)

    suspend fun countSongsInFolder(folderUri: String): Int = library.countAudioFiles(folderUri)

    fun completeOnboarding(folderUri: String?, theme: ThemeMode, accent: AccentColor) {
        viewModelScope.launch {
            library.releaseAccessExcept(setOfNotNull(folderUri?.let { Uri.parse(it) }))
            preferences.completeOnboarding(folderUri, theme, accent)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferences.setThemeMode(mode) }
    }

    fun setAccentColor(color: AccentColor) {
        viewModelScope.launch { preferences.setAccentColor(color) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { preferences.setSortOrder(order) }
    }

    fun setRememberPosition(enabled: Boolean) {
        viewModelScope.launch { preferences.setRememberPosition(enabled) }
    }

    fun rescanLibrary() = library.requestRescan()

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun playFrom(songs: List<Song>, index: Int) {
        player.playSongs(songs, index)
    }

    fun playAll(shuffle: Boolean) = playList(sortedSongs.value, shuffle)

    fun playList(songs: List<Song>, shuffle: Boolean) {
        if (songs.isEmpty()) return
        player.setShuffle(shuffle)
        val start = if (shuffle) songs.indices.random() else 0
        player.playSongs(songs, start)
    }

    fun playNext(song: Song) {
        player.playNext(song)
        notify(R.string.queue_added_next)
    }

    fun addToQueue(song: Song) {
        player.addToQueue(song)
        notify(R.string.queue_added)
    }

    fun playQueueItem(index: Int) = player.playQueueItem(index)
    fun removeQueueItem(index: Int) = player.removeFromQueue(index)
    fun moveQueueItem(from: Int, to: Int) = player.moveInQueue(from, to)
    fun clearQueue() = player.clearQueueKeepingCurrent()

    fun togglePlayPause() = player.togglePlayPause()
    fun seekToNext() = player.seekToNext()
    fun seekToPrevious() = player.seekToPrevious()
    fun seekTo(positionMs: Long) = player.seekTo(positionMs)
    fun toggleShuffle() = player.setShuffle(!player.playbackState.value.isShuffleEnabled)
    fun cycleRepeat() = player.cycleRepeatMode()

    fun toggleFavorite(songId: String) {
        viewModelScope.launch { preferences.toggleFavorite(songId) }
    }

    fun createPlaylist(name: String, firstSongId: String? = null) {
        viewModelScope.launch {
            val created = playlistRepository.create(name, firstSongId)
            notify(
                when {
                    created == null -> R.string.playlist_error
                    firstSongId != null -> R.string.playlist_created_added
                    else -> R.string.playlist_created
                }
            )
        }
    }

    fun renamePlaylist(playlistId: String, name: String) {
        viewModelScope.launch {
            if (!playlistRepository.rename(playlistId, name)) notify(R.string.playlist_error)
        }
    }

    fun deletePlaylist(playlistId: String) {
        viewModelScope.launch {
            if (!playlistRepository.delete(playlistId)) notify(R.string.playlist_error)
        }
    }

    fun addToPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            notify(
                when (playlistRepository.addSong(playlistId, songId)) {
                    AddResult.ADDED -> R.string.playlist_song_added
                    AddResult.ALREADY_PRESENT -> R.string.playlist_song_already
                    AddResult.FAILED -> R.string.playlist_error
                }
            )
        }
    }

    fun removeFromPlaylist(playlistId: String, songId: String) {
        viewModelScope.launch {
            if (!playlistRepository.removeSong(playlistId, songId)) notify(R.string.playlist_error)
        }
    }

    fun moveInPlaylist(playlistId: String, from: Int, to: Int) {
        viewModelScope.launch {
            if (!playlistRepository.moveSong(playlistId, from, to)) notify(R.string.playlist_error)
        }
    }

    fun clearHistory() {
        viewModelScope.launch { preferences.clearHistory() }
    }

    fun startSleepTimer(minutes: Int) = sleepTimer.start(minutes)
    fun cancelSleepTimer() = sleepTimer.cancel()

    fun resetSettings() {
        viewModelScope.launch {
            sleepTimer.cancel()
            player.clearAll()
            queueStore.clear()
            playlistRepository.clearAll()
            library.clearCache()
            library.releaseAccessExcept(emptySet())
            preferences.resetAll()
        }
    }

    private fun notify(@StringRes message: Int) {
        _messages.tryEmit(message)
    }

    private companion object {
        const val STOP_TIMEOUT_MS = 5_000L
        const val SEARCH_DEBOUNCE_MS = 200L
        const val SLEEP_TICK_MS = 1_000L
        const val RECENT_LIMIT = 10
        const val MESSAGE_BUFFER = 4
    }
}

class MainViewModelFactory(private val app: AetherApp) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(
                preferences = app.preferencesRepository,
                library = app.musicRepository,
                player = app.playerController,
                sleepTimer = app.sleepTimer,
                queueStore = app.queueStore,
                playlistRepository = app.playlistRepository
            ) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
