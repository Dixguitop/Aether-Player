package com.aetherplayer.music.ui.screens.onboarding

import android.Manifest
import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.aetherplayer.music.R
import com.aetherplayer.music.data.preferences.AccentColor
import com.aetherplayer.music.data.preferences.ThemeMode
import com.aetherplayer.music.ui.components.folderLabel
import com.aetherplayer.music.ui.components.primaryStorageHint
import com.aetherplayer.music.ui.components.rememberFolderPicker
import com.aetherplayer.music.ui.theme.labelRes
import com.aetherplayer.music.ui.theme.toColor
import com.aetherplayer.music.ui.viewmodel.MainViewModel
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState

@OptIn(ExperimentalPermissionsApi::class)
@Composable
fun OnboardingScreen(
    viewModel: MainViewModel,
    onFinished: () -> Unit
) {
    var step by remember { mutableIntStateOf(0) }
    var selectedFolderUri by remember { mutableStateOf<String?>(null) }
    var selectedTheme by remember { mutableStateOf(ThemeMode.DARK) }
    var selectedAccent by remember { mutableStateOf(AccentColor.PURPLE) }
    var songCountPreview by remember { mutableIntStateOf(-1) }
    var isCheckingFolder by remember { mutableStateOf(false) }

    val pickFolder = rememberFolderPicker { uri ->
        if (viewModel.takeFolderAccess(uri)) selectedFolderUri = uri.toString()
    }

    LaunchedEffect(selectedFolderUri) {
        val folder = selectedFolderUri
        if (folder == null) {
            songCountPreview = -1
        } else {
            isCheckingFolder = true
            songCountPreview = viewModel.countSongsInFolder(folder)
            isCheckingFolder = false
        }
    }

    val audioPermission = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        Manifest.permission.READ_MEDIA_AUDIO
    } else {
        Manifest.permission.READ_EXTERNAL_STORAGE
    }

    val audioPermissionState = rememberPermissionState(audioPermission)
    val notificationPermissionState = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        rememberPermissionState(Manifest.permission.POST_NOTIFICATIONS)
    } else null

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.Center
        ) {
            repeat(4) { index ->
                Box(
                    modifier = Modifier
                        .padding(4.dp)
                        .size(if (index == step) 10.dp else 8.dp)
                        .clip(CircleShape)
                        .background(
                            if (index <= step) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.outline
                        )
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))

        AnimatedContent(targetState = step, label = "onboarding") { currentStep ->
            when (currentStep) {
                0 -> WelcomeStep(onNext = { step = 1 })
                1 -> FolderStep(
                    selectedUri = selectedFolderUri,
                    songCount = songCountPreview,
                    isChecking = isCheckingFolder,
                    onPickMusic = { pickFolder(primaryStorageHint("Music")) },
                    onPickDownload = { pickFolder(primaryStorageHint("Download")) },
                    onPickCustom = { pickFolder(null) },
                    onNext = { step = 2 },
                    onBack = { step = 0 }
                )
                2 -> PermissionsStep(
                    audioGranted = audioPermissionState.status.isGranted,
                    notificationGranted = notificationPermissionState?.status?.isGranted ?: true,
                    onRequestAudio = { audioPermissionState.launchPermissionRequest() },
                    onRequestNotification = { notificationPermissionState?.launchPermissionRequest() },
                    onNext = { step = 3 },
                    onBack = { step = 1 }
                )
                3 -> ThemeStep(
                    selectedTheme = selectedTheme,
                    selectedAccent = selectedAccent,
                    onThemeChange = { selectedTheme = it },
                    onAccentChange = { selectedAccent = it },
                    onFinish = {
                        viewModel.completeOnboarding(selectedFolderUri, selectedTheme, selectedAccent)
                        onFinished()
                    },
                    onBack = { step = 2 },
                    canFinish = true
                )
            }
        }
    }
}

@Composable
private fun WelcomeStep(onNext: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Icon(
            imageVector = Icons.Default.GraphicEq,
            contentDescription = null,
            modifier = Modifier.size(80.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(24.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_title),
            style = MaterialTheme.typography.headlineLarge,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(
            text = stringResource(R.string.onboarding_welcome_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(48.dp))
        Button(onClick = onNext, modifier = Modifier.fillMaxWidth()) {
            Text(stringResource(R.string.onboarding_next))
        }
    }
}

@Composable
private fun FolderStep(
    selectedUri: String?,
    songCount: Int,
    isChecking: Boolean,
    onPickMusic: () -> Unit,
    onPickDownload: () -> Unit,
    onPickCustom: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.onboarding_folder_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_folder_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        Text(
            stringResource(R.string.onboarding_folder_recommendations),
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary
        )
        Spacer(modifier = Modifier.height(8.dp))

        FolderOption(
            icon = Icons.Default.Folder,
            title = stringResource(R.string.onboarding_folder_music),
            subtitle = stringResource(R.string.onboarding_folder_music_hint),
            selected = false,
            onClick = onPickMusic
        )
        Spacer(modifier = Modifier.height(8.dp))
        FolderOption(
            icon = Icons.Default.Download,
            title = stringResource(R.string.onboarding_folder_download),
            subtitle = stringResource(R.string.onboarding_folder_download_hint),
            selected = false,
            onClick = onPickDownload
        )
        Spacer(modifier = Modifier.height(8.dp))
        FolderOption(
            icon = Icons.Default.CreateNewFolder,
            title = stringResource(R.string.onboarding_folder_custom),
            subtitle = if (selectedUri != null) {
                stringResource(R.string.onboarding_folder_selected, folderLabel(selectedUri))
            } else {
                stringResource(R.string.onboarding_folder_custom_hint)
            },
            selected = selectedUri != null,
            onClick = onPickCustom
        )

        if (isChecking) {
            Spacer(modifier = Modifier.height(16.dp))
            Row(verticalAlignment = Alignment.CenterVertically) {
                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                Spacer(Modifier.width(8.dp))
                Text(stringResource(R.string.onboarding_folder_checking), style = MaterialTheme.typography.bodySmall)
            }
        } else if (songCount >= 0 && selectedUri != null) {
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = if (songCount == 0) stringResource(R.string.onboarding_folder_empty)
                else pluralStringResource(R.plurals.songs_found, songCount, songCount),
                style = MaterialTheme.typography.bodyMedium,
                color = if (songCount == 0) MaterialTheme.colorScheme.error
                else MaterialTheme.colorScheme.primary
            )
        }

        Spacer(modifier = Modifier.weight(1f))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.onboarding_back))
            }
            Button(onClick = onNext) {
                Text(stringResource(R.string.onboarding_next))
            }
        }
    }
}

@Composable
private fun FolderOption(
    icon: ImageVector,
    title: String,
    subtitle: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .border(
                width = if (selected) 2.dp else 1.dp,
                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                shape = RoundedCornerShape(12.dp)
            )
            .clickable { onClick() }
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun PermissionsStep(
    audioGranted: Boolean,
    notificationGranted: Boolean,
    onRequestAudio: () -> Unit,
    onRequestNotification: () -> Unit,
    onNext: () -> Unit,
    onBack: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Text(
            text = stringResource(R.string.onboarding_permissions_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_permissions_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(32.dp))

        PermissionCard(
            title = stringResource(R.string.onboarding_permission_audio),
            description = stringResource(R.string.onboarding_permission_audio_desc),
            granted = audioGranted,
            onRequest = onRequestAudio
        )
        Spacer(modifier = Modifier.height(12.dp))
        PermissionCard(
            title = stringResource(R.string.onboarding_permission_notification),
            description = stringResource(R.string.onboarding_permission_notification_desc),
            granted = notificationGranted,
            onRequest = onRequestNotification
        )

        Spacer(modifier = Modifier.weight(1f))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.onboarding_back))
            }
            Button(onClick = onNext) {
                Text(stringResource(R.string.onboarding_next))
            }
        }
    }
}

@Composable
private fun PermissionCard(
    title: String,
    description: String,
    granted: Boolean,
    onRequest: () -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(
            containerColor = if (granted)
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.3f)
            else MaterialTheme.colorScheme.surfaceVariant
        )
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            if (granted) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            } else {
                TextButton(onClick = onRequest) {
                    Text(stringResource(R.string.onboarding_grant))
                }
            }
        }
    }
}

@Composable
private fun ThemeStep(
    selectedTheme: ThemeMode,
    selectedAccent: AccentColor,
    onThemeChange: (ThemeMode) -> Unit,
    onAccentChange: (AccentColor) -> Unit,
    onFinish: () -> Unit,
    onBack: () -> Unit,
    canFinish: Boolean
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        Text(
            text = stringResource(R.string.onboarding_theme_title),
            style = MaterialTheme.typography.headlineMedium
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = stringResource(R.string.onboarding_theme_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(modifier = Modifier.height(24.dp))

        Text(stringResource(R.string.onboarding_theme_label), style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ThemeMode.entries.forEach { mode ->
                FilterChip(
                    selected = selectedTheme == mode,
                    onClick = { onThemeChange(mode) },
                    label = {
                        Text(
                            stringResource(
                                when (mode) {
                                    ThemeMode.SYSTEM -> R.string.settings_theme_system
                                    ThemeMode.LIGHT -> R.string.settings_theme_light
                                    ThemeMode.DARK -> R.string.settings_theme_dark
                                }
                            )
                        )
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(24.dp))
        Text(stringResource(R.string.onboarding_accent_label), style = MaterialTheme.typography.titleMedium)
        Spacer(modifier = Modifier.height(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            AccentColor.entries.forEach { accent ->
                val accentLabel = stringResource(accent.labelRes())
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(accent.toColor())
                        .border(
                            width = if (selectedAccent == accent) 3.dp else 0.dp,
                            color = Color.White,
                            shape = CircleShape
                        )
                        .semantics { contentDescription = accentLabel }
                        .clickable { onAccentChange(accent) }
                )
            }
        }

        Spacer(modifier = Modifier.height(48.dp))

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) {
                Text(stringResource(R.string.onboarding_back))
            }
            Button(onClick = onFinish, enabled = canFinish) {
                Text(stringResource(R.string.onboarding_start))
            }
        }
    }
}
