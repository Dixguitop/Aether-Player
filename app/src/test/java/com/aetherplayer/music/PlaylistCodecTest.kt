package com.aetherplayer.music

import com.aetherplayer.music.data.model.Playlist
import com.aetherplayer.music.data.playlist.PlaylistCodec
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaylistCodecTest {

    private fun playlist(id: String, name: String, songs: List<String> = emptyList()) =
        Playlist(id, name, songs, createdAt = 1000L, updatedAt = 2000L)

    @Test
    fun roundTripKeepsEverything() {
        val original = listOf(
            playlist("a", "Rock 🎸", listOf("s1", "s2", "s3")),
            playlist("b", "Vacía")
        )
        assertEquals(original, PlaylistCodec.decode(PlaylistCodec.encode(original)))
    }

    @Test
    fun namesWithSpecialCharactersSurvive() {
        val name = "Línea1\nLínea2\tTab\\Barra\rFin"
        val decoded = PlaylistCodec.decode(PlaylistCodec.encode(listOf(playlist("x", name, listOf("s")))))
        assertEquals(1, decoded.size)
        assertEquals(name, decoded[0].name)
    }

    @Test
    fun encodedNameNeverContainsRawSeparators() {
        val encoded = PlaylistCodec.encode(listOf(playlist("x", "a\tb\nc")))
        // cabecera + 1 lista + línea final vacía
        assertEquals(3, encoded.split('\n').size)
        assertEquals(5, encoded.split('\n')[1].split('\t').size)
    }

    @Test
    fun wrongHeaderOrEmptyTextGivesEmptyList() {
        assertTrue(PlaylistCodec.decode("").isEmpty())
        assertTrue(PlaylistCodec.decode("basura\nx\t1\t2\tn\t").isEmpty())
    }

    @Test
    fun malformedLinesAreSkippedAndGoodOnesKept() {
        val text = "AETHER_PLAYLISTS\t1\n" +
            "bad line\n" +
            "id1\tNaN\t2\tNombre\ts1\n" +
            "id2\t1\t2\tBuena\ts1,s2\n" +
            "id3\t1\t2\t\ts1\n"
        val decoded = PlaylistCodec.decode(text)
        assertEquals(listOf("id2"), decoded.map { it.id })
        assertEquals(listOf("s1", "s2"), decoded[0].songIds)
    }

    @Test
    fun duplicateIdsAndDuplicateSongsAreDropped() {
        val text = "AETHER_PLAYLISTS\t1\n" +
            "id1\t1\t2\tUna\ts1,s1,s2,\n" +
            "id1\t1\t2\tCopia\ts9\n"
        val decoded = PlaylistCodec.decode(text)
        assertEquals(1, decoded.size)
        assertEquals("Una", decoded[0].name)
        assertEquals(listOf("s1", "s2"), decoded[0].songIds)
    }
}
