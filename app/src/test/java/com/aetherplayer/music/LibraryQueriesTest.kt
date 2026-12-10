package com.aetherplayer.music

import android.net.Uri
import com.aetherplayer.music.data.model.Song
import com.aetherplayer.music.data.preferences.SortOrder
import com.aetherplayer.music.data.repository.LibraryQueries
import io.mockk.mockk
import org.junit.Assert.assertEquals
import org.junit.Assert.assertSame
import org.junit.Assert.assertNull
import org.junit.Test

class LibraryQueriesTest {

    // Uri es una clase de Android: se simula, ya que estas pruebas solo ordenan y agrupan.
    private val uri: Uri = mockk()

    private fun song(
        id: String,
        title: String = "",
        artist: String = "",
        album: String = "",
        durationMs: Long = 0L,
        dateAdded: Long = 0L,
        art: Uri? = null,
        fileName: String = "$id.mp3"
    ) = Song(
        id = id,
        documentId = "doc:$id",
        title = title,
        artist = artist,
        album = album,
        durationMs = durationMs,
        uri = uri,
        albumArtUri = art,
        fileName = fileName,
        dateAdded = dateAdded,
        size = 1L
    )

    private fun ids(songs: List<Song>) = songs.map { it.id }

    @Test
    fun displayFieldsFallBackWhenMetadataIsBlank() {
        val s = song("x", fileName = "Mi Cancion.final.mp3")
        assertEquals("Mi Cancion.final", s.displayTitle)
        assertEquals("Artista desconocido", s.displayArtist)
        assertEquals("Álbum desconocido", s.displayAlbum)
    }

    @Test
    fun sortByTitleIgnoresCase() {
        val songs = listOf(song("1", title = "beta"), song("2", title = "Alfa"), song("3", title = "Charlie"))
        assertEquals(listOf("2", "1", "3"), ids(LibraryQueries.sort(songs, SortOrder.TITLE)))
    }

    @Test
    fun sortByArtistThenTitle() {
        val songs = listOf(
            song("1", title = "b", artist = "Zeta"),
            song("2", title = "z", artist = "alfa"),
            song("3", title = "a", artist = "alfa")
        )
        assertEquals(listOf("3", "2", "1"), ids(LibraryQueries.sort(songs, SortOrder.ARTIST)))
    }

    @Test
    fun sortByAlbumThenTitle() {
        val songs = listOf(
            song("1", title = "b", album = "Y"),
            song("2", title = "a", album = "Y"),
            song("3", title = "z", album = "X")
        )
        assertEquals(listOf("3", "2", "1"), ids(LibraryQueries.sort(songs, SortOrder.ALBUM)))
    }

    @Test
    fun sortByDurationAscendingAndDateDescending() {
        val songs = listOf(
            song("1", durationMs = 300, dateAdded = 10),
            song("2", durationMs = 100, dateAdded = 30),
            song("3", durationMs = 200, dateAdded = 20)
        )
        assertEquals(listOf("2", "3", "1"), ids(LibraryQueries.sort(songs, SortOrder.DURATION)))
        assertEquals(listOf("2", "3", "1"), ids(LibraryQueries.sort(songs, SortOrder.DATE_ADDED)))
    }

    @Test
    fun albumsGroupByAlbumAndArtistAndPickFirstArtwork() {
        val art = mockk<Uri>()
        val songs = listOf(
            song("1", album = "Disco", artist = "A"),
            song("2", album = "Disco", artist = "A", art = art),
            song("3", album = "Disco", artist = "B"),
            song("4", album = "abecedario", artist = "A")
        )
        val albums = LibraryQueries.albums(songs)
        assertEquals(listOf("abecedario", "Disco", "Disco"), albums.map { it.name })
        val discoA = albums.first { it.name == "Disco" && it.artist == "A" }
        assertEquals(listOf("1", "2"), ids(discoA.songs))
        assertSame(art, discoA.albumArtUri)
        assertNull(albums.first { it.name == "Disco" && it.artist == "B" }.albumArtUri)
    }

    @Test
    fun artistsCountDistinctAlbumsAndSongs() {
        val songs = listOf(
            song("1", artist = "A", album = "X"),
            song("2", artist = "A", album = "X"),
            song("3", artist = "A", album = "Y"),
            song("4", artist = "b", album = "Z")
        )
        val artists = LibraryQueries.artists(songs)
        assertEquals(listOf("A", "b"), artists.map { it.name })
        assertEquals(2, artists[0].albumCount)
        assertEquals(3, artists[0].songCount)
        assertEquals(1, artists[1].albumCount)
    }

    @Test
    fun searchMatchesTitleArtistAlbumIgnoringCase() {
        val songs = listOf(
            song("1", title = "Hola Mundo", artist = "Ana", album = "Uno"),
            song("2", title = "Otra", artist = "Pedro", album = "Mundo Feliz"),
            song("3", title = "Nada", artist = "Luis", album = "Dos")
        )
        assertEquals(listOf("1", "2"), ids(LibraryQueries.search(songs, "  MUNDO ")))
        assertEquals(listOf("3"), ids(LibraryQueries.search(songs, "luis")))
    }

    @Test
    fun searchWithBlankQueryOrNoMatchReturnsEmpty() {
        val songs = listOf(song("1", title = "Hola"))
        assertEquals(emptyList<Song>(), LibraryQueries.search(songs, "   "))
        assertEquals(emptyList<Song>(), LibraryQueries.search(songs, "zzz"))
    }
}
