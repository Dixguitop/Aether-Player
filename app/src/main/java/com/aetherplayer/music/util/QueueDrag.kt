package com.aetherplayer.music.util

object QueueDrag {
    fun targetIndex(startIndex: Int, offsetPx: Float, rowHeightPx: Float, itemCount: Int): Int {
        if (itemCount <= 0 || rowHeightPx <= 0f) return startIndex
        val steps = Math.round(offsetPx / rowHeightPx)
        return (startIndex + steps).coerceIn(0, itemCount - 1)
    }

    fun shiftRows(index: Int, startIndex: Int, targetIndex: Int): Int = when {
        index == startIndex -> 0
        startIndex < targetIndex && index in (startIndex + 1)..targetIndex -> -1
        startIndex > targetIndex && index in targetIndex until startIndex -> 1
        else -> 0
    }
}
