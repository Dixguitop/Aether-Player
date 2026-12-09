package com.aetherplayer.music.player

import android.content.ComponentName
import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.core.content.ContextCompat
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.aetherplayer.music.data.model.Song
import com.google.common.util.concurrent.ListenableFuture
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

data class QueueEntry(
    val key: String,
    val id: String,
    val title: String,
    val artist: String,
    val album: String,
    val artworkUri: Uri?
)

data class PlaybackState(
    val isPlaying: Boolean = false,
    val currentIndex: Int = -1,
    val current: QueueEntry? = null,
    val isShuffleEnabled: Boolean = false,
    val repeatMode: Int = Player.REPEAT_MODE_OFF,
    val queue: List<QueueEntry> = emptyList()
)

data class PositionState(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L
)

class PlayerController(
    private val context: Context,
    private val scope: CoroutineScope
) {
    private var controllerFuture: ListenableFuture<MediaController>? = null
    private var controller: MediaController? = null
    private var tickerJob: Job? = null
    private var trackPosition = false
    private var consecutiveErrors = 0
    private var queueEntries: List<QueueEntry> = emptyList()
    private var pendingAction: ((MediaController) -> Unit)? = null

    private val _playbackState = MutableStateFlow(PlaybackState())
    val playbackState: StateFlow<PlaybackState> = _playbackState.asStateFlow()

    private val _positionState = MutableStateFlow(PositionState())
    val positionState: StateFlow<PositionState> = _positionState.asStateFlow()

    private val _connected = MutableStateFlow(false)
    val connected: StateFlow<Boolean> = _connected.asStateFlow()

    private val _playbackErrors = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val playbackErrors: SharedFlow<Unit> = _playbackErrors.asSharedFlow()

    private val playerListener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            if (events.contains(Player.EVENT_TIMELINE_CHANGED)) rebuildQueue(player)
            publishPlayback(player)
            publishPosition(player)
            if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
                if (player.isPlaying) consecutiveErrors = 0
                updateTicker()
            }
        }

        override fun onPlayerError(error: PlaybackException) {
            handlePlaybackError()
        }
    }

    fun connect() {
        if (controllerFuture != null) return
        val token = SessionToken(context, ComponentName(context, AetherMediaService::class.java))
        val future = MediaController.Builder(context, token).buildAsync()
        controllerFuture = future
        future.addListener({
            try {
                val connectedController = future.get()
                controller = connectedController
                connectedController.addListener(playerListener)
                rebuildQueue(connectedController)
                publishPlayback(connectedController)
                publishPosition(connectedController)
                _connected.value = true
                updateTicker()
                pendingAction?.invoke(connectedController)
                pendingAction = null
            } catch (e: Exception) {
                Log.e(TAG, "No se pudo conectar con el servicio de reproducción", e)
                controllerFuture = null
            }
        }, ContextCompat.getMainExecutor(context))
    }

    fun setPositionTracking(enabled: Boolean) {
        trackPosition = enabled
        controller?.let { publishPosition(it) }
        updateTicker()
    }

    fun hasQueue(): Boolean = (controller?.mediaItemCount ?: 0) > 0

    fun currentPositionMs(): Long = controller?.currentPosition?.coerceAtLeast(0L) ?: 0L

    fun playSongs(songs: List<Song>, startIndex: Int = 0, startPositionMs: Long = 0L, play: Boolean = true) {
        if (songs.isEmpty()) return
        val action: (MediaController) -> Unit = { c ->
            c.setMediaItems(songs.map { toMediaItem(it) }, startIndex.coerceIn(songs.indices), startPositionMs.coerceAtLeast(0L))
            c.prepare()
            if (play) c.play() else c.pause()
        }
        val c = controller
        if (c != null) action(c) else pendingAction = action
    }

    fun play() {
        val c = controller ?: return
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        if (c.playbackState == Player.STATE_ENDED) c.seekToDefaultPosition(0)
        c.play()
    }

    fun pause() {
        controller?.pause()
    }

    fun togglePlayPause() {
        if (controller?.isPlaying == true) pause() else play()
    }

    fun seekTo(positionMs: Long) {
        val c = controller ?: return
        c.seekTo(positionMs.coerceAtLeast(0L))
        publishPosition(c)
    }

    fun seekToNext() {
        controller?.seekToNext()
    }

    fun seekToPrevious() {
        controller?.seekToPrevious()
    }

    fun setShuffle(enabled: Boolean) {
        controller?.shuffleModeEnabled = enabled
    }

    fun cycleRepeatMode() {
        val c = controller ?: return
        c.repeatMode = when (c.repeatMode) {
            Player.REPEAT_MODE_OFF -> Player.REPEAT_MODE_ALL
            Player.REPEAT_MODE_ALL -> Player.REPEAT_MODE_ONE
            else -> Player.REPEAT_MODE_OFF
        }
    }

    fun playNext(song: Song) {
        val c = controller
        if (c == null || c.mediaItemCount == 0) {
            playSongs(listOf(song))
            return
        }
        c.addMediaItem(c.currentMediaItemIndex + 1, toMediaItem(song))
    }

    fun addToQueue(song: Song) {
        val c = controller
        if (c == null || c.mediaItemCount == 0) {
            playSongs(listOf(song))
            return
        }
        c.addMediaItem(toMediaItem(song))
    }

    fun removeFromQueue(index: Int) {
        val c = controller ?: return
        if (index in 0 until c.mediaItemCount) c.removeMediaItem(index)
    }

    fun moveInQueue(from: Int, to: Int) {
        val c = controller ?: return
        val count = c.mediaItemCount
        if (from == to || from !in 0 until count || to !in 0 until count) return
        c.moveMediaItem(from, to)
    }

    fun playQueueItem(index: Int) {
        val c = controller ?: return
        if (index !in 0 until c.mediaItemCount) return
        c.seekToDefaultPosition(index)
        if (c.playbackState == Player.STATE_IDLE) c.prepare()
        c.play()
    }

    fun clearQueueKeepingCurrent() {
        val c = controller ?: return
        val count = c.mediaItemCount
        if (count == 0) return
        val current = c.currentMediaItemIndex
        if (current !in 0 until count) {
            c.clearMediaItems()
            return
        }
        if (current + 1 < count) c.removeMediaItems(current + 1, count)
        if (current > 0) c.removeMediaItems(0, current)
    }

    fun clearAll() {
        controller?.let {
            it.stop()
            it.clearMediaItems()
        }
    }

    fun retainOnly(validIds: Set<String>) {
        val c = controller ?: return
        var runEnd = -1
        for (index in c.mediaItemCount - 1 downTo 0) {
            val keep = c.getMediaItemAt(index).mediaId in validIds
            if (!keep && runEnd < 0) runEnd = index + 1
            if (keep && runEnd >= 0) {
                c.removeMediaItems(index + 1, runEnd)
                runEnd = -1
            }
        }
        if (runEnd >= 0) c.removeMediaItems(0, runEnd)
    }

    private fun handlePlaybackError() {
        val c = controller ?: return
        consecutiveErrors++
        if (c.hasNextMediaItem() && consecutiveErrors < c.mediaItemCount) {
            c.seekToNextMediaItem()
            c.prepare()
            c.play()
        } else {
            _playbackErrors.tryEmit(Unit)
        }
    }

    private fun rebuildQueue(player: Player) {
        val count = player.mediaItemCount
        val occurrences = HashMap<String, Int>()
        val entries = ArrayList<QueueEntry>(count)
        for (index in 0 until count) {
            val item = player.getMediaItemAt(index)
            val occurrence = (occurrences[item.mediaId] ?: 0) + 1
            occurrences[item.mediaId] = occurrence
            val metadata = item.mediaMetadata
            entries.add(
                QueueEntry(
                    key = "${item.mediaId}#$occurrence",
                    id = item.mediaId,
                    title = metadata.title?.toString().orEmpty(),
                    artist = metadata.artist?.toString().orEmpty(),
                    album = metadata.albumTitle?.toString().orEmpty(),
                    artworkUri = metadata.artworkUri
                )
            )
        }
        queueEntries = entries
    }

    private fun publishPlayback(player: Player) {
        val index = player.currentMediaItemIndex.takeIf { it in queueEntries.indices } ?: -1
        _playbackState.value = PlaybackState(
            isPlaying = player.isPlaying,
            currentIndex = index,
            current = queueEntries.getOrNull(index),
            isShuffleEnabled = player.shuffleModeEnabled,
            repeatMode = player.repeatMode,
            queue = queueEntries
        )
    }

    private fun publishPosition(player: Player) {
        val duration = player.duration
        _positionState.value = PositionState(
            positionMs = player.currentPosition.coerceAtLeast(0L),
            durationMs = if (duration == C.TIME_UNSET || duration < 0L) 0L else duration
        )
    }

    private fun updateTicker() {
        val shouldRun = trackPosition && controller?.isPlaying == true
        if (!shouldRun) {
            tickerJob?.cancel()
            tickerJob = null
            return
        }
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (isActive) {
                controller?.let { publishPosition(it) }
                delay(POSITION_INTERVAL_MS)
            }
        }
    }

    private fun toMediaItem(song: Song): MediaItem = MediaItem.Builder()
        .setMediaId(song.id)
        .setUri(song.uri)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(song.displayTitle)
                .setArtist(song.displayArtist)
                .setAlbumTitle(song.displayAlbum)
                .setArtworkUri(song.albumArtUri)
                .build()
        )
        .build()

    private companion object {
        const val TAG = "PlayerController"
        const val POSITION_INTERVAL_MS = 500L
    }
}
