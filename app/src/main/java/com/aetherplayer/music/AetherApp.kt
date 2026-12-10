package com.aetherplayer.music

import android.app.Application
import android.content.res.Configuration
import com.aetherplayer.music.data.media.QueueStore
import com.aetherplayer.music.data.model.UnknownLabels
import com.aetherplayer.music.data.preferences.UserPreferencesRepository
import com.aetherplayer.music.data.repository.MusicRepository
import com.aetherplayer.music.data.repository.PlaylistRepository
import com.aetherplayer.music.player.PlaybackCoordinator
import com.aetherplayer.music.player.PlayerController
import com.aetherplayer.music.player.ResumptionProvider
import com.aetherplayer.music.player.SleepTimer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.map

class AetherApp : Application() {

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var musicRepository: MusicRepository
        private set

    lateinit var playerController: PlayerController
        private set

    lateinit var sleepTimer: SleepTimer
        private set

    lateinit var queueStore: QueueStore
        private set

    lateinit var playlistRepository: PlaylistRepository
        private set

    lateinit var playbackCoordinator: PlaybackCoordinator
        private set

    lateinit var resumptionProvider: ResumptionProvider
        private set

    override fun onCreate() {
        super.onCreate()
        refreshUnknownLabels()
        preferencesRepository = UserPreferencesRepository(this)
        musicRepository = MusicRepository(this)
        queueStore = QueueStore(this)
        playlistRepository = PlaylistRepository(this, appScope)
        playerController = PlayerController(this, appScope)
        sleepTimer = SleepTimer(appScope) { playerController.pause() }
        resumptionProvider = ResumptionProvider(preferencesRepository, musicRepository, queueStore)
        playbackCoordinator = PlaybackCoordinator(
            scope = appScope,
            player = playerController,
            preferences = preferencesRepository,
            library = musicRepository,
            queueStore = queueStore
        )
        musicRepository.start(appScope, preferencesRepository.settings.map { it.musicFolderUris })
        playbackCoordinator.start()
        playlistRepository.start()
    }

    override fun onConfigurationChanged(newConfig: Configuration) {
        super.onConfigurationChanged(newConfig)
        // Si cambió el idioma, las listas ya construidas llevan los textos antiguos: se vuelven a generar.
        if (refreshUnknownLabels() && ::musicRepository.isInitialized) musicRepository.requestRescan()
    }

    private fun refreshUnknownLabels(): Boolean =
        UnknownLabels.update(
            artist = resources.getString(R.string.unknown_artist),
            album = resources.getString(R.string.unknown_album)
        )
}
