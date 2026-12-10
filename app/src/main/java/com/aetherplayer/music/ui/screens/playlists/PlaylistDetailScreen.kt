package com.aetherplayer.music.ui.screens.playlists

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material3.AlertDialog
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aetherplayer.music.R
import com.aetherplayer.music.data.model.PlaylistView
import com.aetherplayer.music.ui.components.EmptyState
import com.aetherplayer.music.ui.components.PlaylistNameDialog
import com.aetherplayer.music.ui.components.songItems
import com.aetherplayer.music.ui.viewmodel.MainViewModel

@Composable
fun PlaylistDetailScreen(
    viewModel: MainViewModel,
    playlistId: String,
    onBack: () -> Unit
) {
    val views by viewModel.playlistViews.collectAsStateWithLifecycle()
    val view = views.firstOrNull { it.id == playlistId }
    if (view != null) {
        PlaylistDetailContent(viewModel = viewModel, view = view, onBack = onBack)
    } else {
        // Cargando, o la lista acaba de eliminarse: la navegación de vuelta ya se pidió al borrar.
        Box(modifier = Modifier.fillMaxSize())
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun PlaylistDetailContent(
    viewModel: MainViewModel,
    view: PlaylistView,
    onBack: () -> Unit
) {
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()
    var showRename by remember { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }
    val songs = view.songs

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(view.name, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    IconButton(onClick = { showRename = true }) {
                        Icon(Icons.Default.Edit, contentDescription = stringResource(R.string.playlist_rename))
                    }
                    IconButton(onClick = { showDelete = true }) {
                        Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.playlist_delete))
                    }
                }
            )
        }
    ) { padding ->
        if (songs.isEmpty()) {
            EmptyState(
                modifier = Modifier.padding(padding),
                icon = Icons.Default.QueueMusic,
                title = stringResource(R.string.playlist_empty_title),
                subtitle = stringResource(R.string.playlist_empty_subtitle),
                detail = if (view.missingCount > 0) {
                    pluralStringResource(R.plurals.songs_missing, view.missingCount, view.missingCount)
                } else {
                    null
                }
            )
        } else {
            LazyColumn(modifier = Modifier.padding(padding)) {
                item(key = "actions") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Button(onClick = { viewModel.playList(songs, shuffle = false) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null)
                            Text(stringResource(R.string.home_play_all))
                        }
                        OutlinedButton(onClick = { viewModel.playList(songs, shuffle = true) }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Shuffle, contentDescription = null)
                            Text(stringResource(R.string.home_shuffle))
                        }
                    }
                }
                if (view.missingCount > 0) {
                    item(key = "missing") {
                        Text(
                            text = pluralStringResource(R.plurals.songs_missing, view.missingCount, view.missingCount),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                        )
                    }
                }
                songItems(
                    songs = songs,
                    keyPrefix = "playlist",
                    currentSongId = currentSongId,
                    favoriteIds = favoriteIds,
                    onPlay = { viewModel.playFrom(songs, it) },
                    onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                    onPlayNext = viewModel::playNext,
                    onAddToQueue = viewModel::addToQueue,
                    onRemove = { viewModel.removeFromPlaylist(view.id, it.id) },
                    onMoveUp = { visibleIndex ->
                        val songId = songs[visibleIndex].id
                        val fullIds = view.playlist.songIds
                        val from = fullIds.indexOf(songId)
                        if (from > 0) viewModel.moveInPlaylist(view.id, from, from - 1)
                    },
                    onMoveDown = { visibleIndex ->
                        val songId = songs[visibleIndex].id
                        val fullIds = view.playlist.songIds
                        val from = fullIds.indexOf(songId)
                        if (from >= 0 && from < fullIds.lastIndex) {
                            viewModel.moveInPlaylist(view.id, from, from + 1)
                        }
                    }
                )
            }
        }
    }

    if (showRename) {
        PlaylistNameDialog(
            title = stringResource(R.string.playlist_rename_title),
            confirmLabel = stringResource(R.string.playlist_save),
            initialName = view.name,
            onConfirm = {
                viewModel.renamePlaylist(view.id, it)
                showRename = false
            },
            onDismiss = { showRename = false }
        )
    }

    if (showDelete) {
        AlertDialog(
            onDismissRequest = { showDelete = false },
            title = { Text(stringResource(R.string.playlist_delete)) },
            text = { Text(stringResource(R.string.playlist_delete_confirm, view.name)) },
            confirmButton = {
                TextButton(onClick = {
                    showDelete = false
                    viewModel.deletePlaylist(view.id)
                    onBack()
                }) { Text(stringResource(R.string.playlist_delete_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { showDelete = false }) { Text(stringResource(R.string.playlist_cancel)) }
            }
        )
    }
}
