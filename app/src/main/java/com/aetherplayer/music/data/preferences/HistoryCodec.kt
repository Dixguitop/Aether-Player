package com.aetherplayer.music.data.preferences

data class HistoryRecord(
    val songId: String,
    val playedAt: Long
)

object HistoryCodec {
    private const val RECORD_SEPARATOR = ','
    private const val FIELD_SEPARATOR = ':'
    const val DEFAULT_LIMIT = 200

    fun encode(records: List<HistoryRecord>): String =
        records.joinToString(RECORD_SEPARATOR.toString()) { "${it.songId}$FIELD_SEPARATOR${it.playedAt}" }

    fun decode(raw: String?): List<HistoryRecord> {
        if (raw.isNullOrBlank()) return emptyList()
        val seen = HashSet<String>()
        val result = ArrayList<HistoryRecord>()
        for (part in raw.split(RECORD_SEPARATOR)) {
            val separator = part.indexOf(FIELD_SEPARATOR)
            if (separator <= 0) continue
            val id = part.substring(0, separator)
            val playedAt = part.substring(separator + 1).toLongOrNull() ?: continue
            if (seen.add(id)) result.add(HistoryRecord(id, playedAt))
        }
        return result
    }

    fun record(
        existing: List<HistoryRecord>,
        songId: String,
        playedAt: Long,
        limit: Int = DEFAULT_LIMIT
    ): List<HistoryRecord> {
        val updated = ArrayList<HistoryRecord>(minOf(existing.size + 1, limit))
        updated.add(HistoryRecord(songId, playedAt))
        for (record in existing) {
            if (updated.size >= limit) break
            if (record.songId != songId) updated.add(record)
        }
        return updated
    }
}
