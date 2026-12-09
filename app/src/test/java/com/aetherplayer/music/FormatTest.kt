package com.aetherplayer.music

import com.aetherplayer.music.util.FolderLabels
import com.aetherplayer.music.util.TimeFormat
import org.junit.Assert.assertEquals
import org.junit.Test

class FormatTest {
    @Test
    fun durationFormatting() {
        assertEquals("0:00", TimeFormat.duration(0))
        assertEquals("3:05", TimeFormat.duration(185_000))
        assertEquals("1:02:03", TimeFormat.duration(3_723_000))
    }

    @Test
    fun folderLabels() {
        assertEquals("Interno/Music/Rock", FolderLabels.fromTreeDocumentId("primary:Music/Rock", "Interno"))
        assertEquals("Interno", FolderLabels.fromTreeDocumentId("primary:", "Interno"))
        assertEquals("1A2B-3C4D/Music", FolderLabels.fromTreeDocumentId("1A2B-3C4D:Music", "Interno"))
        assertEquals("Interno", FolderLabels.fromTreeDocumentId(null, "Interno"))
    }
}
