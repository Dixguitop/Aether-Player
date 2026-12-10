package com.aetherplayer.music.util

/**
 * Decide qué cola y qué canción restaurar a partir de los IDs guardados.
 * Genérico para poder probarlo sin dependencias de Android.
 */
class QueuePlan<T>(val items: List<T>, val index: Int) {

    companion object {
        fun <T> build(
            items: List<T>,
            idOf: (T) -> String,
            savedIds: List<String>,
            lastId: String,
            fallbackSort: (List<T>) -> List<T>
        ): QueuePlan<T>? {
            val byId = HashMap<String, T>(items.size * 2)
            for (item in items) byId[idOf(item)] = item
            val saved = savedIds.mapNotNull { byId[it] }
            val queue = saved.ifEmpty { fallbackSort(items) }
            val index = queue.indexOfFirst { idOf(it) == lastId }
            return if (index < 0) null else QueuePlan(queue, index)
        }
    }
}
