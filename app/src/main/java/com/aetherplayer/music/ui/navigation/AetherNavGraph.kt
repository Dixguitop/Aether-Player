package com.aetherplayer.music.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aetherplayer.music.R
import com.aetherplayer.music.ui.components.MiniPlayer
import com.aetherplayer.music.ui.screens.home.HomeScreen
import com.aetherplayer.music.ui.screens.library.AlbumsScreen
import com.aetherplayer.music.ui.screens.library.ArtistsScreen
import com.aetherplayer.music.ui.screens.library.SongsScreen
import com.aetherplayer.music.ui.screens.onboarding.OnboardingScreen
import com.aetherplayer.music.ui.screens.player.FullPlayerScreen
import com.aetherplayer.music.ui.screens.search.SearchScreen
import com.aetherplayer.music.ui.screens.settings.SettingsScreen
import com.aetherplayer.music.ui.viewmodel.MainViewModel


sealed class Screen(val route: String, val titleRes: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    data object Home : Screen("home", R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home)
    data object Songs : Screen("songs", R.string.nav_songs, Icons.Outlined.MusicNote, Icons.Filled.MusicNote)
    data object Albums : Screen("albums", R.string.nav_albums, Icons.Outlined.Album, Icons.Filled.Album)
    data object Artists : Screen("artists", R.string.nav_artists, Icons.Outlined.Person, Icons.Filled.Person)
    data object Settings : Screen("settings", R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings)
    data object Search : Screen("search", R.string.nav_search, Icons.Outlined.Search, Icons.Filled.Search)
    data object FullPlayer : Screen("full_player", 0, Icons.Default.PlayArrow, Icons.Default.PlayArrow)
    data object Onboarding : Screen("onboarding", 0, Icons.Default.Info, Icons.Default.Info)
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Songs,
    Screen.Albums,
    Screen.Artists,
    Screen.Settings
)

@Composable
fun AetherNavGraph(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val preferences by viewModel.preferences.collectAsState()
    val playbackState by viewModel.playbackState.collectAsState()

    val startDestination = if (preferences.onboardingCompleted) Screen.Home.route else Screen.Onboarding.route

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomNavItems.map { it.route }
    val showMiniPlayer = playbackState.currentSong != null &&
            currentRoute != Screen.FullPlayer.route &&
            currentRoute != Screen.Onboarding.route

    Scaffold(
        bottomBar = {
            if (showBottomBar || showMiniPlayer) {
                Column {
                    if (showMiniPlayer) {
                        MiniPlayer(
                            playbackState = playbackState,
                            onTogglePlay = { viewModel.togglePlayPause() },
                            onNext = { viewModel.seekToNext() },
                            onOpenPlayer = { navController.navigate(Screen.FullPlayer.route) }
                        )
                    }
                    if (showBottomBar) {
                        NavigationBar {
                            bottomNavItems.forEach { screen ->
                                val selected = currentRoute == screen.route
                                NavigationBarItem(
                                    selected = selected,
                                    onClick = {
                                        navController.navigate(screen.route) {
                                            popUpTo(navController.graph.findStartDestination().id) {
                                                saveState = true
                                            }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    },
                                    icon = {
                                        Icon(
                                            imageVector = if (selected) screen.selectedIcon else screen.icon,
                                            contentDescription = stringResource(screen.titleRes)
                                        )
                                    },
                                    label = { Text(stringResource(screen.titleRes)) }
                                )
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = startDestination,
            modifier = Modifier.padding(innerPadding)
        ) {
            composable(Screen.Onboarding.route) {
                OnboardingScreen(
                    viewModel = viewModel,
                    onFinished = {
                        navController.navigate(Screen.Home.route) {
                            popUpTo(Screen.Onboarding.route) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Home.route) {
                HomeScreen(viewModel = viewModel, onSearchClick = {
                    navController.navigate(Screen.Search.route)
                })
            }
            composable(Screen.Songs.route) {
                SongsScreen(viewModel = viewModel)
            }
            composable(Screen.Albums.route) {
                AlbumsScreen(viewModel = viewModel)
            }
            composable(Screen.Artists.route) {
                ArtistsScreen(viewModel = viewModel)
            }
            composable(Screen.Settings.route) {
                SettingsScreen(
                    viewModel = viewModel,
                    onReset = {
                        navController.navigate(Screen.Onboarding.route) {
                            popUpTo(0) { inclusive = true }
                        }
                    }
                )
            }
            composable(Screen.Search.route) {
                SearchScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
            composable(Screen.FullPlayer.route) {
                FullPlayerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() }
                )
            }
        }
    }
}
