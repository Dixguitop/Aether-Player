package com.aetherplayer.music.data.media

import android.content.Context
import java.io.File

class QueueStore(context: Context) {

    private val file = File(context.filesDir, FILE_NAME)

    fun read(): List<String> =
        if (file.exists()) file.readLines().filter { it.isNotBlank() } else emptyList()

    fun write(ids: List<String>) {
        if (ids.isEmpty()) file.delete() else file.writeText(ids.joinToString("\n"))
    }

    fun clear() {
        file.delete()
    }

    private companion object {
        const val FILE_NAME = "last_queue.txt"
    }
}
