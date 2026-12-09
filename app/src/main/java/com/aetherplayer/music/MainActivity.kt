package com.aetherplayer.music

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.Surface
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.viewmodel.compose.viewModel
import com.aetherplayer.music.ui.navigation.AetherNavGraph
import com.aetherplayer.music.ui.theme.AetherTheme
import com.aetherplayer.music.ui.viewmodel.MainViewModel
import com.aetherplayer.music.ui.viewmodel.MainViewModelFactory

class MainActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val app = application as AetherApp

        setContent {
            val viewModel: MainViewModel = viewModel(
                factory = MainViewModelFactory(
                    app.preferencesRepository,
                    app.musicRepository,
                    app.playerController
                )
            )

            val preferences by viewModel.preferences.collectAsState()

            AetherTheme(
                themeMode = preferences.themeMode,
                accent = preferences.accentColor
            ) {
                Surface(modifier = Modifier.fillMaxSize()) {
                    AetherNavGraph(viewModel = viewModel)
                }
            }
        }
    }

    override fun onStart() {
        super.onStart()
        (application as AetherApp).playerController.connect()
    }

    override fun onStop() {
        super.onStop()
        // No desconectamos completamente para mantener la sesión de medios
    }
}
