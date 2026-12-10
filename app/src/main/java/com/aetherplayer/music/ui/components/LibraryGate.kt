package com.aetherplayer.music.ui.components

import android.net.Uri
import android.provider.DocumentsContract
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import com.aetherplayer.music.R
import com.aetherplayer.music.data.repository.LibraryState
import com.aetherplayer.music.data.repository.LibraryStatus
import com.aetherplayer.music.util.FolderLabels

@Composable
fun LibraryGate(
    state: LibraryState,
    onPickFolder: () -> Unit,
    onRescan: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    when (state.status) {
        LibraryStatus.UNINITIALIZED -> Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        LibraryStatus.NO_FOLDER -> EmptyState(
            modifier = modifier,
            title = stringResource(R.string.library_no_folder_title),
            subtitle = stringResource(R.string.library_no_folder_subtitle),
            primaryActionLabel = stringResource(R.string.library_pick_folder),
            onPrimaryAction = onPickFolder
        )
        LibraryStatus.PERMISSION_LOST -> EmptyState(
            modifier = modifier,
            title = stringResource(R.string.library_permission_lost_title),
            subtitle = stringResource(R.string.library_permission_lost_subtitle),
            primaryActionLabel = stringResource(R.string.library_pick_folder),
            onPrimaryAction = onPickFolder
        )
        LibraryStatus.ERROR -> EmptyState(
            modifier = modifier,
            title = stringResource(R.string.library_error_title),
            subtitle = stringResource(R.string.library_error_subtitle),
            primaryActionLabel = stringResource(R.string.library_scan),
            onPrimaryAction = onRescan,
            secondaryActionLabel = stringResource(R.string.library_change_folder),
            onSecondaryAction = onPickFolder
        )
        LibraryStatus.EMPTY -> EmptyState(
            modifier = modifier,
            title = stringResource(R.string.library_empty_title),
            subtitle = stringResource(R.string.library_empty_subtitle),
            detail = folderDetail(state.folderUris),
            primaryActionLabel = stringResource(R.string.library_scan),
            onPrimaryAction = onRescan,
            secondaryActionLabel = stringResource(R.string.library_change_folder),
            onSecondaryAction = onPickFolder
        )
        LibraryStatus.READY -> Column(modifier.fillMaxSize()) {
            if (state.isScanning) LinearProgressIndicator(Modifier.fillMaxWidth())
            content()
        }
    }
}

@Composable
fun folderDetail(folderUris: List<String>): String? {
    if (folderUris.isEmpty()) return null
    val labels = ArrayList<String>(folderUris.size)
    for (uri in folderUris) labels.add(folderLabel(uri))
    return stringResource(R.string.library_empty_path, labels.joinToString(", "))
}

@Composable
fun folderLabel(folderUri: String?): String {
    val internal = stringResource(R.string.internal_storage)
    if (folderUri == null) return internal
    val documentId = try {
        DocumentsContract.getTreeDocumentId(Uri.parse(folderUri))
    } catch (e: IllegalArgumentException) {
        null
    }
    return FolderLabels.fromTreeDocumentId(documentId, internal)
}
