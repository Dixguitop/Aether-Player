package com.aetherplayer.music.player

import android.os.SystemClock
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class SleepTimer(
    private val scope: CoroutineScope,
    private val onExpired: () -> Unit
) {
    private val _endAtElapsedMs = MutableStateFlow<Long?>(null)
    val endAtElapsedMs: StateFlow<Long?> = _endAtElapsedMs.asStateFlow()

    private var job: Job? = null

    fun start(minutes: Int) {
        require(minutes > 0)
        job?.cancel()
        val endAt = SystemClock.elapsedRealtime() + minutes * MILLIS_PER_MINUTE
        _endAtElapsedMs.value = endAt
        job = scope.launch {
            while (true) {
                val remaining = endAt - SystemClock.elapsedRealtime()
                if (remaining <= 0L) break
                delay(remaining.coerceAtMost(MAX_WAIT_MS))
            }
            _endAtElapsedMs.value = null
            job = null
            onExpired()
        }
    }

    fun cancel() {
        job?.cancel()
        job = null
        _endAtElapsedMs.value = null
    }

    private companion object {
        const val MILLIS_PER_MINUTE = 60_000L
        const val MAX_WAIT_MS = 30_000L
    }
}
