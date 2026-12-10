package com.aetherplayer.music.ui.screens.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.annotation.RequiresApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.aetherplayer.music.BuildConfig
import com.aetherplayer.music.R
import com.aetherplayer.music.data.preferences.AccentColor
import com.aetherplayer.music.data.preferences.SortOrder
import com.aetherplayer.music.data.preferences.ThemeMode
import com.aetherplayer.music.ui.components.SleepTimerDialog
import com.aetherplayer.music.ui.components.folderLabel
import com.aetherplayer.music.ui.components.rememberFolderPicker
import com.aetherplayer.music.ui.theme.labelRes
import com.aetherplayer.music.ui.theme.toColor
import com.aetherplayer.music.util.TimeFormat
import com.aetherplayer.music.ui.viewmodel.MainViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    viewModel: MainViewModel,
    onReset: () -> Unit
) {
    val preferences by viewModel.settings.collectAsStateWithLifecycle()
    val sleepRemaining by viewModel.sleepRemainingMs.collectAsStateWithLifecycle()
    var showSleepDialog by remember { mutableStateOf(false) }
    var showResetDialog by remember { mutableStateOf(false) }
    var showThemeDialog by remember { mutableStateOf(false) }
    var showAccentDialog by remember { mutableStateOf(false) }
    var showSortDialog by remember { mutableStateOf(false) }
    var folderToRemove by remember { mutableStateOf<String?>(null) }
    val libraryState by viewModel.libraryState.collectAsStateWithLifecycle()

    val pickFolder = rememberFolderPicker { viewModel.onFolderPicked(it) }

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
                    subtitle = stringResource(preferences.accentColor.labelRes()),
                    onClick = { showAccentDialog = true }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    val context = LocalContext.current
                    SettingsItem(
                        title = stringResource(R.string.settings_language),
                        subtitle = stringResource(R.string.settings_language_hint),
                        onClick = { openAppLanguageSettings(context) }
                    )
                }
            }

            SettingsSection(title = stringResource(R.string.settings_library)) {
                if (preferences.musicFolderUris.isEmpty()) {
                    SettingsItem(
                        title = stringResource(R.string.settings_folder),
                        subtitle = stringResource(R.string.settings_folder_none)
                    )
                } else {
                    for (folder in preferences.musicFolderUris) {
                        FolderRow(
                            label = folderLabel(folder),
                            subtitle = if (folder in libraryState.unavailableFolders) {
                                stringResource(R.string.settings_folder_unavailable)
                            } else {
                                stringResource(R.string.settings_folder)
                            },
                            onRemove = { folderToRemove = folder }
                        )
                    }
                }
                SettingsItem(
                    title = stringResource(R.string.settings_folder_add),
                    subtitle = stringResource(R.string.settings_folder_add_hint),
                    onClick = { pickFolder(null) }
                )
                SettingsItem(
                    title = stringResource(R.string.settings_rescan),
                    subtitle = stringResource(R.string.settings_rescan_hint),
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

            SettingsSection(title = stringResource(R.string.settings_playback)) {
                SettingsSwitchItem(
                    title = stringResource(R.string.settings_remember_position),
                    subtitle = stringResource(R.string.settings_remember_position_hint),
                    checked = preferences.rememberPosition,
                    onCheckedChange = viewModel::setRememberPosition
                )
                SettingsItem(
                    title = stringResource(R.string.sleep_timer_title),
                    subtitle = if (sleepRemaining > 0L) {
                        stringResource(R.string.sleep_timer_active, TimeFormat.duration(sleepRemaining))
                    } else {
                        stringResource(R.string.sleep_timer_inactive)
                    },
                    onClick = { showSleepDialog = true }
                )
            }

            SettingsSection(title = stringResource(R.string.settings_about)) {
                SettingsItem(
                    title = stringResource(R.string.app_full_name),
                    subtitle = stringResource(R.string.settings_version, BuildConfig.VERSION_NAME)
                )
                SettingsItem(
                    title = stringResource(R.string.settings_reset),
                    subtitle = stringResource(R.string.settings_reset_hint),
                    onClick = { showResetDialog = true }
                )
            }

            Spacer(Modifier.height(32.dp))
        }
    }

    folderToRemove?.let { folder ->
        AlertDialog(
            onDismissRequest = { folderToRemove = null },
            title = { Text(stringResource(R.string.settings_folder_remove_title)) },
            text = { Text(stringResource(R.string.settings_folder_remove_confirm, folderLabel(folder))) },
            confirmButton = {
                TextButton(onClick = {
                    viewModel.removeFolder(folder)
                    folderToRemove = null
                }) { Text(stringResource(R.string.settings_folder_remove_yes)) }
            },
            dismissButton = {
                TextButton(onClick = { folderToRemove = null }) {
                    Text(stringResource(R.string.settings_folder_remove_no))
                }
            }
        )
    }

    if (showSleepDialog) {
        SleepTimerDialog(
            remainingMs = sleepRemaining,
            onStart = viewModel::startSleepTimer,
            onCancelTimer = viewModel::cancelSleepTimer,
            onDismiss = { showSleepDialog = false }
        )
    }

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
                        val label = stringResource(accent.labelRes())
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(accent.toColor())
                                .border(
                                    width = if (preferences.accentColor == accent) 3.dp else 0.dp,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    shape = CircleShape
                                )
                                .semantics { contentDescription = label }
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

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun openAppLanguageSettings(context: Context) {
    val intent = Intent(
        android.provider.Settings.ACTION_APP_LOCALE_SETTINGS,
        Uri.fromParts("package", context.packageName, null)
    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    try {
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Log.w("SettingsScreen", "Este dispositivo no tiene ajustes de idioma por app", e)
    }
}

@Composable
private fun FolderRow(
    label: String,
    subtitle: String,
    onRemove: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 16.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(label, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        IconButton(onClick = onRemove) {
            Icon(
                Icons.Default.Close,
                contentDescription = stringResource(R.string.settings_folder_remove_title)
            )
        }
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

@Composable
private fun SettingsSwitchItem(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
