package com.aetherplayer.music.ui.components

import android.net.Uri
import android.provider.DocumentsContract
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState

private const val EXTERNAL_STORAGE_AUTHORITY = "com.android.externalstorage.documents"

fun primaryStorageHint(relativePath: String): Uri =
    DocumentsContract.buildDocumentUri(EXTERNAL_STORAGE_AUTHORITY, "primary:$relativePath")

@Composable
fun rememberFolderPicker(onPicked: (Uri) -> Unit): (Uri?) -> Unit {
    val latestCallback = rememberUpdatedState(onPicked)
    val launcher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { uri ->
        if (uri != null) latestCallback.value(uri)
    }
    return remember(launcher) { { initialUri: Uri? -> launcher.launch(initialUri) } }
}
