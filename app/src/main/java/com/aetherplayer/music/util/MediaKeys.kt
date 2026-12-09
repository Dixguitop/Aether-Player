package com.aetherplayer.music.util

object MediaKeys {
    private const val PRIMARY_VOLUME = "primary"
    private const val EXTERNAL_PRIMARY_VOLUME = "external_primary"
    private const val INTERNAL_ROOT = "/storage/emulated/0/"
    private const val SDCARD_ROOT = "/sdcard/"
    private const val STORAGE_ROOT = "/storage/"

    fun canonical(volume: String, path: String): String =
        volume.lowercase() + ":" + path.trim('/').lowercase()

    fun fromDocumentId(documentId: String): String? {
        val separator = documentId.indexOf(':')
        if (separator <= 0) return null
        return canonical(documentId.substring(0, separator), documentId.substring(separator + 1))
    }

    fun fromMediaStore(volumeName: String?, relativePath: String?, displayName: String): String {
        val volume = if (volumeName.isNullOrBlank() || volumeName == EXTERNAL_PRIMARY_VOLUME) {
            PRIMARY_VOLUME
        } else {
            volumeName
        }
        return canonical(volume, (relativePath ?: "") + displayName)
    }

    fun fromDataPath(path: String?): String? {
        if (path.isNullOrBlank()) return null
        return when {
            path.startsWith(INTERNAL_ROOT) -> canonical(PRIMARY_VOLUME, path.removePrefix(INTERNAL_ROOT))
            path.startsWith(SDCARD_ROOT) -> canonical(PRIMARY_VOLUME, path.removePrefix(SDCARD_ROOT))
            path.startsWith(STORAGE_ROOT) -> {
                val rest = path.removePrefix(STORAGE_ROOT)
                val separator = rest.indexOf('/')
                if (separator <= 0) null else canonical(rest.substring(0, separator), rest.substring(separator + 1))
            }
            else -> null
        }
    }
}
