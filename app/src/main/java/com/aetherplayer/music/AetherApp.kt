package com.aetherplayer.music

import android.app.Application
import com.aetherplayer.music.data.preferences.UserPreferencesRepository
import com.aetherplayer.music.data.repository.MusicRepository
import com.aetherplayer.music.player.PlayerController

class AetherApp : Application() {

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var musicRepository: MusicRepository
        private set

    lateinit var playerController: PlayerController
        private set

    override fun onCreate() {
        super.onCreate()
        preferencesRepository = UserPreferencesRepository(this)
        musicRepository = MusicRepository(this)
        playerController = PlayerController(this)
    }
}
