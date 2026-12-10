package com.aetherplayer.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import com.aetherplayer.music.ui.navigation.AetherNavGraph
import com.aetherplayer.music.ui.theme.AetherTheme
import com.aetherplayer.music.ui.viewmodel.MainViewModel
import com.aetherplayer.music.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModelFactory(application as AetherApp)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        val splash = installSplashScreen()
        super.onCreate(savedInstanceState)
        splash.setKeepOnScreenCondition { !viewModel.settings.value.isLoaded }
        enableEdgeToEdge()

        setContent {
            val settings by viewModel.settings.collectAsState()
            AetherTheme(
                themeMode = settings.themeMode,
                accent = settings.accentColor
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    if (settings.isLoaded) AetherNavGraph(viewModel = viewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        val player = (application as AetherApp).playerController
        player.connect()
        player.setPositionTracking(true)
        (application as AetherApp).musicRepository.rescanIfStale()
    }

    override fun onStop() {
        val app = application as AetherApp
        app.playerController.setPositionTracking(false)
        app.playbackCoordinator.flush()
        super.onStop()
    }
}
