package com.aetherplayer.music

import com.aetherplayer.music.util.QueuePlan
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QueuePlanTest {

    private val library = listOf("a", "b", "c", "d")
    private val sortDescending: (List<String>) -> List<String> = { it.sortedDescending() }

    @Test
    fun usesSavedQueueInSavedOrderAndFindsLastSong() {
        val plan = QueuePlan.build(library, { it }, listOf("c", "a", "d"), "a", sortDescending)!!
        assertEquals(listOf("c", "a", "d"), plan.items)
        assertEquals(1, plan.index)
    }

    @Test
    fun dropsSavedIdsThatNoLongerExist() {
        val plan = QueuePlan.build(library, { it }, listOf("x", "b", "y", "c"), "c", sortDescending)!!
        assertEquals(listOf("b", "c"), plan.items)
        assertEquals(1, plan.index)
    }

    @Test
    fun fallsBackToSortedLibraryWhenNothingSaved() {
        val plan = QueuePlan.build(library, { it }, emptyList(), "b", sortDescending)!!
        assertEquals(listOf("d", "c", "b", "a"), plan.items)
        assertEquals(2, plan.index)
    }

    @Test
    fun fallsBackWhenAllSavedIdsAreGone() {
        val plan = QueuePlan.build(library, { it }, listOf("x", "y"), "a", sortDescending)!!
        assertEquals(listOf("d", "c", "b", "a"), plan.items)
        assertEquals(3, plan.index)
    }

    @Test
    fun returnsNullWhenLastSongIsNotInQueue() {
        assertNull(QueuePlan.build(library, { it }, listOf("a", "b"), "d", sortDescending))
        assertNull(QueuePlan.build(library, { it }, emptyList(), "zzz", sortDescending))
    }
}
