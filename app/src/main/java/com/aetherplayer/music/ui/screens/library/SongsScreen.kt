package com.aetherplayer.music.ui.screens.library

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aetherplayer.music.R
import com.aetherplayer.music.data.preferences.SortOrder
import com.aetherplayer.music.ui.components.EmptyLibrary
import com.aetherplayer.music.ui.components.SongItem
import com.aetherplayer.music.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SongsScreen(viewModel: MainViewModel) {
    val songs by viewModel.songs.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val sorted = viewModel.getSortedSongs()

    var showSortMenu by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.nav_songs)) },
                actions = {
                    Box {
                        TextButton(onClick = { showSortMenu = true }) {
                            Text("Ordenar")
                        }
                        DropdownMenu(expanded = showSortMenu, onDismissRequest = { showSortMenu = false }) {
                            SortOrder.entries.forEach { order ->
                                DropdownMenuItem(
                                    text = {
                                        Text(
                                            when (order) {
                                                SortOrder.TITLE -> stringResource(R.string.sort_title)
                                                SortOrder.ARTIST -> stringResource(R.string.sort_artist)
                                                SortOrder.ALBUM -> stringResource(R.string.sort_album)
                                                SortOrder.DURATION -> stringResource(R.string.sort_duration)
                                                SortOrder.DATE_ADDED -> stringResource(R.string.sort_date)
                                            }
                                        )
                                    },
                                    onClick = {
                                        viewModel.setSortOrder(order)
                                        showSortMenu = false
                                    }
                                )
                            }
                        }
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                isScanning -> CircularProgressIndicator(Modifier.align(androidx.compose.ui.Alignment.Center))
                sorted.isEmpty() -> EmptyLibrary(
                    folderPath = preferences.musicFolderUri,
                    onRescan = { viewModel.rescanLibrary() },
                    onChangeFolder = {}
                )
                else -> LazyColumn {
                    items(sorted, key = { it.id }) { song ->
                        SongItem(
                            song = song,
                            isPlaying = playbackState.currentSong?.id == song.id,
                            onClick = { viewModel.playSong(song) }
                        )
                    }
                    item { Spacer(Modifier.height(80.dp)) }
                }
            }
        }
    }
}
