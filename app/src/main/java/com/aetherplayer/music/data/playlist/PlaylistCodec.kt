package com.aetherplayer.music.data.playlist

import com.aetherplayer.music.data.model.Playlist

/**
 * Formato de texto propio (sin dependencias de Android, probable en JVM):
 *   AETHER_PLAYLISTS<TAB>1
 *   id<TAB>createdAt<TAB>updatedAt<TAB>nombre-escapado<TAB>id1,id2,...
 * El nombre escapa \, tabulador, salto de línea y retorno de carro.
 */
object PlaylistCodec {

    private const val HEADER = "AETHER_PLAYLISTS\t1"

    fun encode(playlists: List<Playlist>): String {
        val out = StringBuilder(HEADER).append('\n')
        for (playlist in playlists) {
            out.append(playlist.id).append('\t')
                .append(playlist.createdAt).append('\t')
                .append(playlist.updatedAt).append('\t')
                .append(escape(playlist.name)).append('\t')
                .append(playlist.songIds.joinToString(",")).append('\n')
        }
        return out.toString()
    }

    fun decode(text: String): List<Playlist> {
        val lines = text.split('\n')
        if (lines.first() != HEADER) return emptyList()
        val result = ArrayList<Playlist>()
        val seen = HashSet<String>()
        for (index in 1 until lines.size) {
            val parts = lines[index].split('\t')
            if (parts.size < 5) continue
            val id = parts[0]
            val createdAt = parts[1].toLongOrNull() ?: continue
            val updatedAt = parts[2].toLongOrNull() ?: continue
            val name = unescape(parts[3])
            if (id.isBlank() || name.isBlank() || !seen.add(id)) continue
            val songIds = if (parts[4].isBlank()) {
                emptyList()
            } else {
                parts[4].split(',').filter { it.isNotBlank() }.distinct()
            }
            result.add(Playlist(id, name, songIds, createdAt, updatedAt))
        }
        return result
    }

    internal fun escape(value: String): String {
        val out = StringBuilder(value.length + 8)
        for (char in value) {
            when (char) {
                '\\' -> out.append("\\\\")
                '\t' -> out.append("\\t")
                '\n' -> out.append("\\n")
                '\r' -> out.append("\\r")
                else -> out.append(char)
            }
        }
        return out.toString()
    }

    internal fun unescape(value: String): String {
        val out = StringBuilder(value.length)
        var index = 0
        while (index < value.length) {
            val char = value[index]
            if (char == '\\' && index + 1 < value.length) {
                when (val next = value[index + 1]) {
                    't' -> out.append('\t')
                    'n' -> out.append('\n')
                    'r' -> out.append('\r')
                    '\\' -> out.append('\\')
                    else -> out.append(char).append(next)
                }
                index += 2
            } else {
                out.append(char)
                index++
            }
        }
        return out.toString()
    }
}
