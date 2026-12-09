package com.aetherplayer.music.ui.screens.home

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.aetherplayer.music.R
import com.aetherplayer.music.ui.components.EmptyLibrary
import com.aetherplayer.music.ui.components.SongItem
import com.aetherplayer.music.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    viewModel: MainViewModel,
    onSearchClick: () -> Unit
) {
    val songs by viewModel.songs.collectAsState()
    val isScanning by viewModel.isScanning.collectAsState()
    val preferences by viewModel.preferences.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()
    val sortedSongs = viewModel.getSortedSongs()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(stringResource(R.string.app_name), style = MaterialTheme.typography.titleLarge)
                        if (songs.isNotEmpty()) {
                            Text(
                                text = stringResource(R.string.library_songs_count, songs.size),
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
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding).fillMaxSize()) {
            when {
                isScanning -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = androidx.compose.ui.Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
                sortedSongs.isEmpty() -> {
                    EmptyLibrary(
                        folderPath = preferences.musicFolderUri,
                        onRescan = { viewModel.rescanLibrary() },
                        onChangeFolder = { /* se maneja en ajustes */ }
                    )
                }
                else -> {
                    LazyColumn {
                        items(sortedSongs, key = { it.id }) { song ->
                            SongItem(
                                song = song,
                                isPlaying = playbackState.currentSong?.id == song.id,
                                onClick = { viewModel.playSong(song) }
                            )
                        }
                        item { Spacer(modifier = Modifier.height(80.dp)) }
                    }
                }
            }
        }
    }
}
