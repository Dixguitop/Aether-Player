package com.aetherplayer.music

import com.aetherplayer.music.util.StableId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class StableIdTest {
    @Test
    fun sameDocumentProducesSameId() {
        assertEquals(StableId.forDocument("primary:Music/a.mp3"), StableId.forDocument("primary:Music/a.mp3"))
    }

    @Test
    fun sameNameInDifferentFoldersProducesDifferentIds() {
        assertNotEquals(StableId.forDocument("primary:Music/A/song.mp3"), StableId.forDocument("primary:Music/B/song.mp3"))
    }

    @Test
    fun idHasFixedHexLength() {
        val id = StableId.forDocument("1A2B-3C4D:Music/x.flac")
        assertEquals(24, id.length)
        assertEquals(true, id.all { it in '0'..'9' || it in 'a'..'f' })
    }
}
