package com.aetherplayer.music

import com.aetherplayer.music.data.preferences.HistoryCodec
import com.aetherplayer.music.data.preferences.HistoryRecord
import org.junit.Assert.assertEquals
import org.junit.Test

class HistoryCodecTest {
    @Test
    fun encodeAndDecodeRoundTrip() {
        val records = listOf(HistoryRecord("aaa", 300L), HistoryRecord("bbb", 200L))
        assertEquals(records, HistoryCodec.decode(HistoryCodec.encode(records)))
    }

    @Test
    fun replayMovesSongToFrontWithoutDuplicates() {
        val existing = listOf(HistoryRecord("a", 3L), HistoryRecord("b", 2L), HistoryRecord("c", 1L))
        val updated = HistoryCodec.record(existing, "b", 10L)
        assertEquals(listOf("b", "a", "c"), updated.map { it.songId })
        assertEquals(10L, updated.first().playedAt)
    }

    @Test
    fun limitIsRespected() {
        var records = emptyList<HistoryRecord>()
        for (i in 1..10) records = HistoryCodec.record(records, "id$i", i.toLong(), limit = 5)
        assertEquals(5, records.size)
        assertEquals("id10", records.first().songId)
    }

    @Test
    fun malformedInputIsIgnored() {
        assertEquals(listOf(HistoryRecord("ok", 5L)), HistoryCodec.decode("bad,ok:5,x:notanumber,"))
        assertEquals(emptyList<HistoryRecord>(), HistoryCodec.decode(null))
    }
}
