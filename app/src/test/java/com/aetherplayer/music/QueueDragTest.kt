package com.aetherplayer.music

import com.aetherplayer.music.util.QueueDrag
import org.junit.Assert.assertEquals
import org.junit.Test

class QueueDragTest {
    @Test
    fun targetIndexFollowsOffsetAndIsClamped() {
        assertEquals(3, QueueDrag.targetIndex(1, 200f, 100f, 10))
        assertEquals(0, QueueDrag.targetIndex(1, -900f, 100f, 10))
        assertEquals(9, QueueDrag.targetIndex(8, 900f, 100f, 10))
        assertEquals(2, QueueDrag.targetIndex(2, 30f, 100f, 10))
    }

    @Test
    fun rowsBetweenStartAndTargetShift() {
        assertEquals(-1, QueueDrag.shiftRows(2, 1, 3))
        assertEquals(-1, QueueDrag.shiftRows(3, 1, 3))
        assertEquals(0, QueueDrag.shiftRows(4, 1, 3))
        assertEquals(1, QueueDrag.shiftRows(2, 4, 2))
        assertEquals(0, QueueDrag.shiftRows(1, 4, 2))
        assertEquals(0, QueueDrag.shiftRows(1, 1, 3))
    }
}
