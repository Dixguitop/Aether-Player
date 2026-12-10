package com.aetherplayer.music

import com.aetherplayer.music.util.FolderList
import org.junit.Assert.assertEquals
import org.junit.Test

class FolderListTest {

    @Test
    fun migratesLegacySingleFolder() {
        assertEquals(listOf("tree/a"), FolderList.fromPrefs(null, "tree/a"))
    }

    @Test
    fun newSetWinsOverLegacy() {
        assertEquals(listOf("tree/b", "tree/c"), FolderList.fromPrefs(setOf("tree/c", "tree/b"), "tree/a"))
    }

    @Test
    fun emptyWhenNothingStored() {
        assertEquals(emptyList<String>(), FolderList.fromPrefs(null, null))
        assertEquals(emptyList<String>(), FolderList.fromPrefs(null, ""))
        assertEquals(emptyList<String>(), FolderList.fromPrefs(emptySet(), "tree/a"))
    }

    @Test
    fun addIgnoresDuplicatesAndBlanksAndKeepsOrder() {
        val one = FolderList.add(emptyList(), "tree/b")
        val two = FolderList.add(one, "tree/a")
        assertEquals(listOf("tree/a", "tree/b"), two)
        assertEquals(two, FolderList.add(two, "tree/a"))
        assertEquals(two, FolderList.add(two, " "))
    }

    @Test
    fun removeDropsOnlyThatFolder() {
        assertEquals(listOf("tree/b"), FolderList.remove(listOf("tree/a", "tree/b"), "tree/a"))
        assertEquals(listOf("tree/a"), FolderList.remove(listOf("tree/a"), "tree/zzz"))
    }
}
