package com.aetherplayer.music.util

import java.security.MessageDigest

object StableId {
    private const val ID_LENGTH = 24
    private val HEX_DIGITS = "0123456789abcdef".toCharArray()

    fun forDocument(documentId: String): String =
        sha256Hex("saf:$documentId").take(ID_LENGTH)

    private fun sha256Hex(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray(Charsets.UTF_8))
        val builder = StringBuilder(digest.size * 2)
        for (byte in digest) {
            val v = byte.toInt() and 0xFF
            builder.append(HEX_DIGITS[v ushr 4]).append(HEX_DIGITS[v and 0x0F])
        }
        return builder.toString()
    }
}
