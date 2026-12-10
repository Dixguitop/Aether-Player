package com.aetherplayer.music.ui.screens.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aetherplayer.music.R
import com.aetherplayer.music.ui.components.LibraryGate
import com.aetherplayer.music.ui.components.rememberFolderPicker
import com.aetherplayer.music.ui.components.songItems
import com.aetherplayer.music.ui.viewmodel.MainViewModel

private const val HOME_HISTORY_LIMIT = 5

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onSearchClick: () -> Unit,
    onHistoryClick: () -> Unit,
    onPlaylistsClick: () -> Unit
) {
    val library by viewModel.libraryState.collectAsStateWithLifecycle()
    val history by viewModel.history.collectAsStateWithLifecycle()
    val recentlyAdded by viewModel.recentlyAdded.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    val pickFolder = rememberFolderPicker { viewModel.onFolderPicked(it) }
    val historySongs = remember(history) { history.map { it.song } }
    val recentHistory = remember(historySongs) { historySongs.take(HOME_HISTORY_LIMIT) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        if (library.songs.isNotEmpty()) {
                            Text(
                                text = pluralStringResource(R.plurals.songs_count, library.songs.size, library.songs.size),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                actions = {
                    IconButton(onClick = onSearchClick) {
                        Icon(Icons.Default.Search, contentDescription = stringResource(R.string.nav_search))
                    }
                    IconButton(onClick = onPlaylistsClick) {
                        Icon(Icons.Default.QueueMusic, contentDescription = stringResource(R.string.nav_playlists))
                    }
                    IconButton(onClick = onHistoryClick) {
                        Icon(Icons.Default.History, contentDescription = stringResource(R.string.nav_history))
                    }
                    IconButton(onClick = { pickFolder(null) }) {
                        Icon(Icons.Default.FolderOpen, contentDescription = stringResource(R.string.library_change_folder))
                    }
                }
            )
        }
    ) { padding ->
        LibraryGate(
            state = library,
            onPickFolder = { pickFolder(null) },
            onRescan = viewModel::rescanLibrary,
            modifier = Modifier.padding(padding)
        ) {
            LazyColumn {
                item(key = "actions") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(onClick = { viewModel.playAll(shuffle = false) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Text(stringResource(R.string.home_play_all))
                        }
                        OutlinedButton(onClick = { viewModel.playAll(shuffle = true) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Shuffle, contentDescription = null)
                            Text(stringResource(R.string.home_shuffle))
                        }
                    }
                }
                if (recentHistory.isNotEmpty()) {
                    item(key = "history-header") {
                        SectionHeader(
                            title = stringResource(R.string.home_recent),
                            actionLabel = stringResource(R.string.home_see_all),
                            onAction = onHistoryClick
                        )
                    }
                    songItems(
                        songs = recentHistory,
                        keyPrefix = "history",
                        currentSongId = currentSongId,
                        favoriteIds = favoriteIds,
                        onPlay = { viewModel.playFrom(historySongs, it) },
                        onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                        onPlayNext = viewModel::playNext,
                        onAddToQueue = viewModel::addToQueue
                    )
                }
                if (recentlyAdded.isNotEmpty()) {
                    item(key = "recent-header") {
                        SectionHeader(title = stringResource(R.string.home_recently_added))
                    }
                    songItems(
                        songs = recentlyAdded,
                        keyPrefix = "added",
                        currentSongId = currentSongId,
                        favoriteIds = favoriteIds,
                        onPlay = { viewModel.playFrom(recentlyAdded, it) },
                        onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                        onPlayNext = viewModel::playNext,
                        onAddToQueue = viewModel::addToQueue
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 8.dp, top = 8.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.primary
        )
        if (actionLabel != null && onAction != null) {
            TextButton(onClick = onAction) { Text(actionLabel) }
        }
    }
}
