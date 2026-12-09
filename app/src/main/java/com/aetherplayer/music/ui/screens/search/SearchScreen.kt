package com.aetherplayer.music.ui.screens.search

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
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
fun SearchScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val query by viewModel.searchQuery.collectAsStateWithLifecycle()
    val results by viewModel.searchResults.collectAsStateWithLifecycle()
    val favoriteIds by viewModel.favoriteIds.collectAsStateWithLifecycle()
    val currentSongId by viewModel.currentSongId.collectAsStateWithLifecycle()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    TextField(
                        value = query,
                        onValueChange = viewModel::setSearchQuery,
                        placeholder = { Text(stringResource(R.string.search_hint)) },
                        singleLine = true,
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = MaterialTheme.colorScheme.surface,
                            unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                            focusedIndicatorColor = MaterialTheme.colorScheme.primary,
                            unfocusedIndicatorColor = MaterialTheme.colorScheme.outline
                        ),
                        trailingIcon = {
                            if (query.isNotEmpty()) {
                                IconButton(onClick = { viewModel.setSearchQuery("") }) {
                                    Icon(Icons.Default.Clear, contentDescription = stringResource(R.string.action_clear))
                                }
                            }
                        },
                        modifier = Modifier
                    )
                },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                }
            )
        }
    ) { padding ->
        when {
            query.isBlank() -> EmptyState(
                modifier = Modifier.padding(padding),
                icon = Icons.Default.Search,
                title = stringResource(R.string.nav_search),
                subtitle = stringResource(R.string.search_start)
            )
            results.isEmpty() -> EmptyState(
                modifier = Modifier.padding(padding),
                icon = Icons.Default.Search,
                title = stringResource(R.string.no_results),
                subtitle = query
            )
            else -> LazyColumn(modifier = Modifier.padding(padding)) {
                songItems(
                    songs = results,
                    keyPrefix = "search",
                    currentSongId = currentSongId,
                    favoriteIds = favoriteIds,
                    onPlay = { viewModel.playFrom(results, it) },
                    onToggleFavorite = { viewModel.toggleFavorite(it.id) },
                    onPlayNext = viewModel::playNext,
                    onAddToQueue = viewModel::addToQueue
                )
            }
        }
    }
}
