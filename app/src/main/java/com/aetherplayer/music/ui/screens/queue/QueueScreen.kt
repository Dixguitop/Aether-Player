package com.aetherplayer.music.ui.screens.queue

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DragHandle
import androidx.compose.material.icons.filled.QueueMusic
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.zIndex
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aetherplayer.music.R
import com.aetherplayer.music.ui.components.ArtworkThumb
import com.aetherplayer.music.ui.components.EmptyState
import com.aetherplayer.music.ui.viewmodel.MainViewModel
import com.aetherplayer.music.util.QueueDrag

private val ROW_HEIGHT = 64.dp

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun QueueScreen(viewModel: MainViewModel, onBack: () -> Unit) {
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    val queue = playback.queue
    val rowHeightPx = with(LocalDensity.current) { ROW_HEIGHT.toPx() }
    var draggingIndex by remember { mutableIntStateOf(-1) }
    var dragOffset by remember { mutableFloatStateOf(0f) }
    val targetIndex = if (draggingIndex >= 0) {
        QueueDrag.targetIndex(draggingIndex, dragOffset, rowHeightPx, queue.size)
    } else {
        -1
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.queue_title_count, queue.size)) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.action_back))
                    }
                },
                actions = {
                    if (queue.size > 1) {
                        TextButton(onClick = viewModel::clearQueue) { Text(stringResource(R.string.queue_clear)) }
                    }
                }
            )
        }
    ) { padding ->
        if (queue.isEmpty()) {
            EmptyState(
                modifier = Modifier.padding(padding),
                icon = Icons.Default.QueueMusic,
                title = stringResource(R.string.queue_empty_title),
                subtitle = stringResource(R.string.queue_empty_subtitle)
            )
        } else {
            LazyColumn(modifier = Modifier.padding(padding)) {
                itemsIndexed(queue, key = { _, entry -> entry.key }) { index, entry ->
                    val isDragging = index == draggingIndex
                    val shift = if (draggingIndex >= 0) QueueDrag.shiftRows(index, draggingIndex, targetIndex) else 0
                    val isCurrent = index == playback.currentIndex
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(ROW_HEIGHT)
                            .zIndex(if (isDragging) 1f else 0f)
                            .graphicsLayer {
                                translationY = if (isDragging) dragOffset else shift * rowHeightPx
                            }
                            .background(
                                if (isDragging) MaterialTheme.colorScheme.surfaceVariant
                                else MaterialTheme.colorScheme.background
                            )
                            .clickable { viewModel.playQueueItem(index) }
                            .padding(horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Default.DragHandle,
                            contentDescription = stringResource(R.string.queue_reorder),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier
                                .padding(8.dp)
                                .pointerInput(entry.key) {
                                    detectDragGestures(
                                        onDragStart = {
                                            draggingIndex = index
                                            dragOffset = 0f
                                        },
                                        onDrag = { change, amount ->
                                            change.consume()
                                            dragOffset += amount.y
                                        },
                                        onDragEnd = {
                                            val from = draggingIndex
                                            val to = QueueDrag.targetIndex(from, dragOffset, rowHeightPx, queue.size)
                                            draggingIndex = -1
                                            dragOffset = 0f
                                            if (from >= 0 && from != to) viewModel.moveQueueItem(from, to)
                                        },
                                        onDragCancel = {
                                            draggingIndex = -1
                                            dragOffset = 0f
                                        }
                                    )
                                }
                        )
                        ArtworkThumb(entry.artworkUri, 44)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = entry.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = entry.artist,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        IconButton(onClick = { viewModel.removeQueueItem(index) }) {
                            Icon(Icons.Default.Close, contentDescription = stringResource(R.string.queue_remove))
                        }
                    }
                }
            }
        }
    }
}
