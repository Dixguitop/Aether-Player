package com.aetherplayer.music.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.aetherplayer.music.data.model.Song
import com.aetherplayer.music.data.preferences.*
import com.aetherplayer.music.data.repository.MusicRepository
import com.aetherplayer.music.player.PlaybackState
import com.aetherplayer.music.player.PlayerController
import kotlinx.coroutines.flow.*
import kotlinx.coroutines.launch

class MainViewModel(
    private val preferencesRepository: UserPreferencesRepository,
    private val musicRepository: MusicRepository,
    private val playerController: PlayerController
) : ViewModel() {

    val preferences: StateFlow<AppPreferences> = preferencesRepository.preferencesFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), AppPreferences())

    val songs: StateFlow<List<Song>> = musicRepository.songs
    val isScanning: StateFlow<Boolean> = musicRepository.isScanning
    val scanError: StateFlow<String?> = musicRepository.scanError

    val playbackState: StateFlow<PlaybackState> = playerController.playbackState

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    val searchResults: StateFlow<List<Song>> = combine(songs, searchQuery) { songList, query ->
        if (query.isBlank()) emptyList() else musicRepository.search(query)
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    init {
        viewModelScope.launch {
            preferences.collect { prefs ->
                if (prefs.onboardingCompleted) {
                    musicRepository.scanLibrary(prefs.musicFolderUri)
                }
            }
        }
    }

    fun completeOnboarding(folderUri: String?) {
        viewModelScope.launch {
            preferencesRepository.setMusicFolderUri(folderUri)
            preferencesRepository.setOnboardingCompleted(true)
            musicRepository.scanLibrary(folderUri)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch { preferencesRepository.setThemeMode(mode) }
    }

    fun setAccentColor(color: AccentColor) {
        viewModelScope.launch { preferencesRepository.setAccentColor(color) }
    }

    fun setSortOrder(order: SortOrder) {
        viewModelScope.launch { preferencesRepository.setSortOrder(order) }
    }

    fun setMusicFolder(uri: String?) {
        viewModelScope.launch {
            preferencesRepository.setMusicFolderUri(uri)
            musicRepository.scanLibrary(uri)
        }
    }

    fun rescanLibrary() {
        viewModelScope.launch {
            musicRepository.scanLibrary(preferences.value.musicFolderUri)
        }
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun playSong(song: Song) {
        val queue = getSortedSongs()
        playerController.playSong(song, queue)
    }

    fun playAll(startIndex: Int = 0) {
        val queue = getSortedSongs()
        if (queue.isNotEmpty()) {
            playerController.setQueue(queue, startIndex)
            playerController.play()
        }
    }

    fun togglePlayPause() = playerController.togglePlayPause()
    fun seekToNext() = playerController.seekToNext()
    fun seekToPrevious() = playerController.seekToPrevious()
    fun seekTo(position: Long) = playerController.seekTo(position)
    fun toggleShuffle() {
        val current = playbackState.value.isShuffleEnabled
        playerController.setShuffle(!current)
    }
    fun cycleRepeat() = playerController.cycleRepeatMode()

    fun getSortedSongs(): List<Song> {
        return musicRepository.getSortedSongs(preferences.value.sortOrder)
    }

    fun getAlbums() = musicRepository.getAlbums()
    fun getArtists() = musicRepository.getArtists()

    fun resetSettings() {
        viewModelScope.launch {
            preferencesRepository.resetAll()
        }
    }
}


class MainViewModelFactory(
    private val preferencesRepository: UserPreferencesRepository,
    private val musicRepository: MusicRepository,
    private val playerController: PlayerController
) : ViewModelProvider.Factory {
    @Suppress("UNCHECKED_CAST")
    override fun <T : ViewModel> create(modelClass: Class<T>): T {
        if (modelClass.isAssignableFrom(MainViewModel::class.java)) {
            return MainViewModel(preferencesRepository, musicRepository, playerController) as T
        }
        throw IllegalArgumentException("Unknown ViewModel class")
    }
}
