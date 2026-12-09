package com.aetherplayer.music.data.media

import android.content.ContentResolver
import android.net.Uri
import android.provider.DocumentsContract
import android.util.Log
import java.io.IOException
import java.util.Locale

class DocumentTreeScanner(private val resolver: ContentResolver) {

    fun listAudioFiles(treeUri: Uri, checkActive: () -> Unit): List<ScannedFile> {
        val rootId = DocumentsContract.getTreeDocumentId(treeUri)
        val pending = ArrayDeque<String>()
        val visitedDirectories = HashSet<String>()
        val seenFiles = HashSet<String>()
        val result = ArrayList<ScannedFile>()
        pending.addLast(rootId)
        visitedDirectories.add(rootId)

        while (pending.isNotEmpty()) {
            checkActive()
            val parentId = pending.removeFirst()
            val isRoot = parentId == rootId
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentId)
            val cursor = try {
                resolver.query(childrenUri, PROJECTION, null, null, null)
            } catch (e: SecurityException) {
                throw e
            } catch (e: Exception) {
                if (isRoot) throw IOException("No se pudo leer la carpeta", e)
                Log.w(TAG, "No se pudo listar $parentId", e)
                null
            }
            if (cursor == null) {
                if (isRoot) throw IOException("El proveedor de documentos no respondió")
                continue
            }
            cursor.use {
                val idColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val modifiedColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val sizeColumn = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                while (it.moveToNext()) {
                    val documentId = it.getString(idColumn) ?: continue
                    val name = it.getString(nameColumn) ?: continue
                    val mime = it.getString(mimeColumn)
                    if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                        if (visitedDirectories.add(documentId)) pending.addLast(documentId)
                        continue
                    }
                    if (!isAudio(name, mime)) continue
                    if (!seenFiles.add(documentId)) continue
                    result.add(
                        ScannedFile(
                            documentId = documentId,
                            name = name,
                            lastModified = if (it.isNull(modifiedColumn)) 0L else it.getLong(modifiedColumn),
                            size = if (it.isNull(sizeColumn)) 0L else it.getLong(sizeColumn)
                        )
                    )
                }
            }
        }
        return result
    }

    private fun isAudio(name: String, mime: String?): Boolean {
        val extension = name.substringAfterLast('.', "").lowercase(Locale.ROOT)
        if (extension in EXCLUDED_EXTENSIONS) return false
        if (extension in AUDIO_EXTENSIONS) return true
        return mime != null && (mime.startsWith("audio/") || mime == "application/ogg")
    }

    private companion object {
        const val TAG = "DocumentTreeScanner"

        val PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
            DocumentsContract.Document.COLUMN_SIZE
        )

        val AUDIO_EXTENSIONS = setOf(
            "mp3", "flac", "wav", "aac", "m4a", "ogg", "oga", "opus", "wma", "aiff", "aif", "mka", "amr", "mid", "midi"
        )

        val EXCLUDED_EXTENSIONS = setOf("m3u", "m3u8", "pls", "cue", "txt", "jpg", "jpeg", "png", "lrc")
    }
}
