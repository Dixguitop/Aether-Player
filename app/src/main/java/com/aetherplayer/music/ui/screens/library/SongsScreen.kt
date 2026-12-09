package com.aetherplayer.music.ui.screens.library

import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aetherplayer.music.R
import com.aetherplayer.music.data.preferences.SortOrder
import com.aetherplayer.music.ui.components.LibraryGate
import com.aetherplayer.music.ui.components.rememberFolderPicker
import com.aetherplayer.music.ui.components.songItems
import com.aetherplayer.music.ui.viewmodel.MainViewModel

@Composable
fun sortOrderLabel(order: SortOrder): String = stringResource(
    when (order) {
        SortOrder.TITLE -> R.string.sort_title
        SortOrder.ARTIST -> R.string.sort_artist
        SortOrder.ALBUM -> R.string.sort_album
        SortOrder.DURATION -> R.string.sort_duration
        SortOrder.DATE_ADDED -> R.string.sort_date
    }
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsScreen(viewModel: MainViewModel) {
    val library by viewModel.libraryState.collectAsStateWithLifecycle()
    val songs by viewModel.sortedSongs.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    val pickFolder = rememberFolderPicker { viewModel.onFolderPicked(it) }
    var showSortMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_songs)) },
                actions = {
                    Box {
                        TextButton(onClick = { showSortMenu = true }) {
                            Text(stringResource(R.string.sort_menu))
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            SortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = { Text(sortOrderLabel(order)) },
                                    onClick = {
                                        viewModel.setSortOrder(order)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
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
                songItems(
                    songs = songs,
                    keyPrefix = "song",
                    currentSongId = currentSongId,
                    favoriteIds = favoriteIds,
                    onPlay = { viewModel.playFrom(songs, it) },
                    onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                    onPlayNext = viewModel::playNext,
                    onAddToQueue = viewModel::addToQueue
                )
            }
        }
    }
}
