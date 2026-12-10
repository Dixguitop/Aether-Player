package com.aetherplayer.music

import android.net.Uri
import com.aetherplayer.music.data.model.Song
import com.aetherplayer.music.data.model.UnknownLabels
import io.mockk.mockk
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class UnknownLabelsTest {

    private val uri: Uri = mockk()

    private fun song(artist: String, album: String) = Song(
        id = "1", documentId = "d", title = "t", artist = artist, album = album,
        durationMs = 0L, uri = uri, albumArtUri = null, fileName = "t.mp3", dateAdded = 0L, size = 1L
    )

    @After
    fun restoreDefaults() {
        UnknownLabels.update("Artista desconocido", "Álbum desconocido")
    }

    @Test
    fun blankMetadataUsesCurrentLabelsAndFollowsLanguageChanges() {
        val blank = song("", " ")
        assertEquals("Artista desconocido", blank.displayArtist)
        assertTrue(UnknownLabels.update("Unknown artist", "Unknown album"))
        assertEquals("Unknown artist", blank.displayArtist)
        assertEquals("Unknown album", blank.displayAlbum)
    }

    @Test
    fun realMetadataIsNeverReplaced() {
        UnknownLabels.update("Unknown artist", "Unknown album")
        val s = song("Ana", "Disco")
        assertEquals("Ana", s.displayArtist)
        assertEquals("Disco", s.displayAlbum)
    }

    @Test
    fun updateReportsWhetherAnythingChanged() {
        assertFalse(UnknownLabels.update("Artista desconocido", "Álbum desconocido"))
        assertTrue(UnknownLabels.update("X", "Álbum desconocido"))
        assertFalse(UnknownLabels.update("X", "Álbum desconocido"))
    }
}
