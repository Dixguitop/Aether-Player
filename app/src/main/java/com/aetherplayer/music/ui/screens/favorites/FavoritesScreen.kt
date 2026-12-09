package com.aetherplayer.music.ui.screens.favorites

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aetherplayer.music.R
import com.aetherplayer.music.ui.components.EmptyState
import com.aetherplayer.music.ui.components.songItems
import com.aetherplayer.music.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun FavoritesScreen(viewModel: MainViewModel) {
    val songs by viewModel.favoriteSongs.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()

    Scaffold(topBar = { TopAppBar(title = { Text(stringResource(R.string.favorites_title)) }) }) { padding ->
        if (songs.isEmpty()) {
            EmptyState(
                modifier = Modifier.padding(padding),
                icon = Icons.Default.Favorite,
                title = stringResource(R.string.favorites_empty_title),
                subtitle = stringResource(R.string.favorites_empty_subtitle)
            )
        } else {
            LazyColumn(modifier = Modifier.padding(padding)) {
                songItems(
                    songs = songs,
                    keyPrefix = "favorite",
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
