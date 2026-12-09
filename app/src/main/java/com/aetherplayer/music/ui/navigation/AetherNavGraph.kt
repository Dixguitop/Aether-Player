package com.aetherplayer.music.ui.navigation

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Album
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.aetherplayer.music.R
import com.aetherplayer.music.ui.components.MiniPlayer
import com.aetherplayer.music.ui.screens.favorites.FavoritesScreen
import com.aetherplayer.music.ui.screens.history.HistoryScreen
import com.aetherplayer.music.ui.screens.home.HomeScreen
import com.aetherplayer.music.ui.screens.library.AlbumsScreen
import com.aetherplayer.music.ui.screens.library.ArtistsScreen
import com.aetherplayer.music.ui.screens.library.SongsScreen
import com.aetherplayer.music.ui.screens.onboarding.OnboardingScreen
import com.aetherplayer.music.ui.screens.player.FullPlayerScreen
import com.aetherplayer.music.ui.screens.queue.QueueScreen
import com.aetherplayer.music.ui.screens.search.SearchScreen
import com.aetherplayer.music.ui.screens.settings.SettingsScreen
import com.aetherplayer.music.ui.viewmodel.MainViewModel

sealed class Screen(val route: String, val titleRes: Int, val icon: ImageVector, val selectedIcon: ImageVector) {
    data object Home : Screen("home", R.string.nav_home, Icons.Outlined.Home, Icons.Filled.Home)
    data object Songs : Screen("songs", R.string.nav_songs, Icons.Outlined.MusicNote, Icons.Filled.MusicNote)
    data object Albums : Screen("albums", R.string.nav_albums, Icons.Outlined.Album, Icons.Filled.Album)
    data object Artists : Screen("artists", R.string.nav_artists, Icons.Outlined.Person, Icons.Filled.Person)
    data object Favorites : Screen("favorites", R.string.nav_favorites, Icons.Outlined.FavoriteBorder, Icons.Filled.Favorite)
    data object Settings : Screen("settings", R.string.nav_settings, Icons.Outlined.Settings, Icons.Filled.Settings)
    data object Search : Screen("search", R.string.nav_search, Icons.Filled.Info, Icons.Filled.Info)
    data object History : Screen("history", R.string.nav_history, Icons.Filled.Info, Icons.Filled.Info)
    data object Queue : Screen("queue", R.string.nav_queue, Icons.Filled.Info, Icons.Filled.Info)
    data object FullPlayer : Screen("full_player", R.string.player_now_playing, Icons.Filled.PlayArrow, Icons.Filled.PlayArrow)
    data object Onboarding : Screen("onboarding", R.string.app_name, Icons.Filled.Info, Icons.Filled.Info)
}

val bottomNavItems = listOf(
    Screen.Home,
    Screen.Songs,
    Screen.Albums,
    Screen.Artists,
    Screen.Favorites,
    Screen.Settings
)

private val bottomNavRoutes = bottomNavItems.map { it.route }.toSet()

@Composable
fun AetherNavGraph(viewModel: MainViewModel) {
    val navController = rememberNavController()
    val settings by viewModel.settings.collectAsStateWithLifecycle()
    val hasCurrentSong by viewModel.hasCurrentSong.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    val startDestination = remember {
        if (settings.onboardingCompleted) Screen.Home.route else Screen.Onboarding.route
    }

    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route

    val showBottomBar = currentRoute in bottomNavRoutes
    val showMiniPlayer = hasCurrentSong &&
            currentRoute != Screen.FullPlayer.route &&
            currentRoute != Screen.Queue.route &&
            currentRoute != Screen.Onboarding.route

    LaunchedEffect(viewModel) {
        viewModel.messages.collect { message ->
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(context.getString(message))
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = { SnackbarHost(snackbarHostState) },
        bottomBar = {
            if (showBottomBar || showMiniPlayer) {
                Column {
                    if (showMiniPlayer) {
                        MiniPlayerHost(
                            viewModel = viewModel,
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
                                    label = {
                                        Text(
                                            text = stringResource(screen.titleRes),
                                            maxLines = 1
                                        )
                                    },
                                    alwaysShowLabel = false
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
                HomeScreen(
                    viewModel = viewModel,
                    onSearchClick = { navController.navigate(Screen.Search.route) },
                    onHistoryClick = { navController.navigate(Screen.History.route) }
                )
            }
            composable(Screen.Songs.route) { SongsScreen(viewModel = viewModel) }
            composable(Screen.Albums.route) { AlbumsScreen(viewModel = viewModel) }
            composable(Screen.Artists.route) { ArtistsScreen(viewModel = viewModel) }
            composable(Screen.Favorites.route) { FavoritesScreen(viewModel = viewModel) }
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
                SearchScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screen.History.route) {
                HistoryScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screen.Queue.route) {
                QueueScreen(viewModel = viewModel, onBack = { navController.popBackStack() })
            }
            composable(Screen.FullPlayer.route) {
                FullPlayerScreen(
                    viewModel = viewModel,
                    onBack = { navController.popBackStack() },
                    onOpenQueue = { navController.navigate(Screen.Queue.route) }
                )
            }
        }
    }
}

@Composable
private fun MiniPlayerHost(viewModel: MainViewModel, onOpenPlayer: () -> Unit) {
    val playback by viewModel.playback.collectAsStateWithLifecycle()
    MiniPlayer(
        playbackState = playback,
        onTogglePlay = viewModel::togglePlayPause,
        onNext = viewModel::seekToNext,
        onOpenPlayer = onOpenPlayer
    )
}
