package com.aetherplayer.music.ui.screens.settings

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp

import com.aetherplayer.music.BuildConfig
import com.aetherplayer.music.R
import com.aetherplayer.music.data.preferences.AccentColor
import com.aetherplayer.music.data.preferences.SortOrder
import com.aetherplayer.music.data.preferences.ThemeMode
import com.aetherplayer.music.ui.theme.toColor
import com.aetherplayer.music.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onReset: () -> Unit
) {
    val preferences by viewModel.preferences.collectAsState()
    val context = LocalContext.current
    var showResetDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAccentDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }

    val folderLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocumentTree()
    ) { uri: Uri? ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
                viewModel.setMusicFolder(uri.toString())
            } catch (e: SecurityException) {
                e.printStackTrace()
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(title = { Text(stringResource(R.string.settings_title)) })
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .padding(padding)
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
        ) {
            // Apariencia
            SettingsSection(title = stringResource(R.string.settings_appearance)) {
                SettingsItem(
                    title = stringResource(R.string.settings_theme),
                    subtitle = when (preferences.themeMode) {
                        ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                        ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                        ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                    },
                    onClick = { showThemeDialog = true }
                )
                SettingsItem(
                    title = stringResource(R.string.settings_accent),
                    subtitle = preferences.accentColor.name.lowercase().replaceFirstChar { it.uppercase() },
                    onClick = { showAccentDialog = true }
                )
            }

            // Biblioteca
            SettingsSection(title = stringResource(R.string.settings_library)) {
                SettingsItem(
                    title = stringResource(R.string.settings_folder),
                    subtitle = preferences.musicFolderUri?.takeLast(40) ?: "No seleccionada",
                    onClick = { folderLauncher.launch(null) }
                )
                SettingsItem(
                    title = stringResource(R.string.settings_rescan),
                    subtitle = "Actualizar lista de canciones",
                    onClick = { viewModel.rescanLibrary() }
                )
                SettingsItem(
                    title = stringResource(R.string.settings_sort),
                    subtitle = when (preferences.sortOrder) {
                        SortOrder.TITLE -> stringResource(R.string.sort_title)
                        SortOrder.ARTIST -> stringResource(R.string.sort_artist)
                        SortOrder.ALBUM -> stringResource(R.string.sort_album)
                        SortOrder.DURATION -> stringResource(R.string.sort_duration)
                        SortOrder.DATE_ADDED -> stringResource(R.string.sort_date)
                    },
                    onClick = { showSortDialog = true }
                )
            }

            // Acerca de
            SettingsSection(title = stringResource(R.string.settings_about)) {
                SettingsItem(
                    title = stringResource(R.string.app_full_name),
                    subtitle = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME)
                )
                SettingsItem(
                    title = stringResource(R.string.settings_reset),
                    subtitle = "Volver al asistente inicial",
                    onClick = { showResetDialog = true }
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    // Diálogos
    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text(stringResource(R.string.settings_theme)) },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.themeMode == mode,
                                onClick = {
                                    viewModel.setThemeMode(mode)
                                    showThemeDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when (mode) {
                                    ThemeMode.SYSTEM -> stringResource(R.string.settings_theme_system)
                                    ThemeMode.LIGHT -> stringResource(R.string.settings_theme_light)
                                    ThemeMode.DARK -> stringResource(R.string.settings_theme_dark)
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showAccentDialog) {
        AlertDialog(
            onDismissRequest = { showAccentDialog = false },
            title = { Text(stringResource(R.string.settings_accent)) },
            text = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    AccentColor.entries.forEach { accent ->
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.toColor())
                                .clickable {
                                    viewModel.setAccentColor(accent)
                                    showAccentDialog = false
                                }
                        )

                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showAccentDialog = false }) {
                    Text(stringResource(R.string.action_ok))
                }
            }
        )
    }

    if (showSortDialog) {
        AlertDialog(
            onDismissRequest = { showSortDialog = false },
            title = { Text(stringResource(R.string.settings_sort)) },
            text = {
                Column {
                    SortOrder.entries.forEach { order ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    viewModel.setSortOrder(order)
                                    showSortDialog = false
                                }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            RadioButton(
                                selected = preferences.sortOrder == order,
                                onClick = {
                                    viewModel.setSortOrder(order)
                                    showSortDialog = false
                                }
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                when (order) {
                                    SortOrder.TITLE -> stringResource(R.string.sort_title)
                                    SortOrder.ARTIST -> stringResource(R.string.sort_artist)
                                    SortOrder.ALBUM -> stringResource(R.string.sort_album)
                                    SortOrder.DURATION -> stringResource(R.string.sort_duration)
                                    SortOrder.DATE_ADDED -> stringResource(R.string.sort_date)
                                }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showSortDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.settings_reset)) },
            text = { Text(stringResource(R.string.settings_reset_confirm)) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.resetSettings()
                    showResetDialog = false
                    onReset()
                }) {
                    Text(stringResource(R.string.settings_reset_yes))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.settings_reset_no))
                }
            }
        )
    }
}

@Composable
private fun SettingsSection(
    title: String,
    content: @Composable ColumnScope.() -> Unit
) {
    Column(modifier = Modifier.padding(vertical = 8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
        )
        content()
    }
}

@Composable
private fun SettingsItem(
    title: String,
    subtitle: String? = null,
    onClick: (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable { onClick() } else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            if (subtitle != null) {
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (onClick != null) {
            Icon(
                Icons.Default.ChevronRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
