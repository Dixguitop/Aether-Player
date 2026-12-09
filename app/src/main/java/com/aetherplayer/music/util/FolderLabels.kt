package com.aetherplayer.music.util

object FolderLabels {
    private const val PRIMARY_VOLUME = "primary"

    fun fromTreeDocumentId(treeDocumentId: String?, internalStorageName: String): String {
        if (treeDocumentId.isNullOrBlank()) return internalStorageName
        val separator = treeDocumentId.indexOf(':')
        if (separator < 0) return treeDocumentId
        val volume = treeDocumentId.substring(0, separator)
        val path = treeDocumentId.substring(separator + 1).trim('/')
        val volumeName = if (volume == PRIMARY_VOLUME) internalStorageName else volume
        return if (path.isEmpty()) volumeName else "$volumeName/$path"
    }
}
