package com.aetherplayer.music

import com.aetherplayer.music.util.MediaKeys
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class MediaKeysTest {
    @Test
    fun documentIdAndMediaStoreRowMatch() {
        val fromDocument = MediaKeys.fromDocumentId("primary:Music/Rock/a.mp3")
        val fromStore = MediaKeys.fromMediaStore("external_primary", "Music/Rock/", "a.mp3")
        assertEquals(fromDocument, fromStore)
    }

    @Test
    fun removableVolumeIsCaseInsensitive() {
        val fromDocument = MediaKeys.fromDocumentId("1A2B-3C4D:Music/a.mp3")
        val fromStore = MediaKeys.fromMediaStore("1a2b-3c4d", "Music/", "a.mp3")
        assertEquals(fromDocument, fromStore)
    }

    @Test
    fun legacyDataPathMatchesDocumentId() {
        assertEquals(
            MediaKeys.fromDocumentId("primary:Music/a.mp3"),
            MediaKeys.fromDataPath("/storage/emulated/0/Music/a.mp3")
        )
        assertEquals(
            MediaKeys.fromDocumentId("1A2B-3C4D:Music/a.mp3"),
            MediaKeys.fromDataPath("/storage/1A2B-3C4D/Music/a.mp3")
        )
    }

    @Test
    fun invalidInputsReturnNull() {
        assertNull(MediaKeys.fromDocumentId("nodelimiter"))
        assertNull(MediaKeys.fromDataPath(null))
        assertNull(MediaKeys.fromDataPath("/data/local/a.mp3"))
    }
}
