package com.aetherplayer.music.util

/** Operaciones puras sobre la lista de carpetas de música (orden estable, sin duplicados). */
object FolderList {

    /** Lee el conjunto nuevo; si no existe, migra la clave antigua de carpeta única. */
    fun fromPrefs(stored: Set<String>?, legacy: String?): List<String> {
        val base: Collection<String> = when {
            stored != null -> stored
            !legacy.isNullOrBlank() -> listOf(legacy)
            else -> emptyList()
        }
        return base.filter { it.isNotBlank() }.distinct().sorted()
    }

    fun add(current: List<String>, uri: String): List<String> =
        if (uri.isBlank() || uri in current) current else (current + uri).sorted()

    fun remove(current: List<String>, uri: String): List<String> =
        current.filterNot { it == uri }
}
