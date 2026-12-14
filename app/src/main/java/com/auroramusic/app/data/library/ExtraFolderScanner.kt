package com.auroramusic.app.data.library

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.DocumentsContract
import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.domain.library.Track
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Escaneo de carpetas adicionales elegidas por el usuario (P3.7-C7).
 *
 * Lee árboles SAF concedidos con `ACTION_OPEN_DOCUMENT_TREE` + permiso
 * persistente (sin `MANAGE_EXTERNAL_STORAGE`) vía [DocumentsContract] —
 * sin dependencias nuevas — y extrae metadatos con
 * [MediaMetadataRetriever] sobre cada documento de audio. Esos archivos
 * complementan a MediaStore: el usuario los elige en Ajustes → Biblioteca
 * → Carpetas adicionales (p. ej. Descargas, Telegram, WhatsApp), donde
 * Android a menudo no indexa el audio como música.
 *
 * - Topes defensivos: profundidad máxima y nº máximo de archivos para no
 *   congelar el teléfono ante una carpeta enorme.
 * - Una carpeta no disponible (permiso revocado, borrada) se omite sin
 *   romper el escaneo del resto.
 * - `albumArtUri` queda a `null` en esta primera versión: la portada
 *   embebida exigiría cachear el bitmap a un archivo propio (fase posterior);
 *   las filas muestran su fallback (solo el icono en Biblioteca).
 */
@Singleton
class ExtraFolderScanner @Inject constructor(
    @ApplicationContext private val context: Context,
) {

    /** Escanea las URIs de árbol dadas y devuelve sus pistas de audio. */
    suspend fun scan(treeUriStrings: List<String>): List<Track> = withContext(Dispatchers.IO) {
        val out = mutableListOf<Track>()
        var budget = MAX_FILES
        for (treeString in treeUriStrings.distinct()) {
            if (budget <= 0) break
            val treeUri = runCatching { Uri.parse(treeString) }.getOrNull() ?: continue
            val rootId = runCatching { DocumentsContract.getTreeDocumentId(treeUri) }
                .getOrNull() ?: continue
            budget = walk(treeUri, rootId, depth = 0, budget = budget, out = out)
        }
        out
    }

    private fun walk(
        treeUri: Uri,
        parentDocId: String,
        depth: Int,
        budget: Int,
        out: MutableList<Track>,
    ): Int {
        if (depth > MAX_DEPTH || budget <= 0) return budget
        val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
        val cursor = runCatching {
            context.contentResolver.query(childrenUri, PROJECTION, null, null, null)
        }.getOrNull() ?: return budget
        var remaining = budget
        cursor.use {
            val idIdx = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
            val nameIdx = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
            val mimeIdx = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
            val sizeIdx = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
            val modifiedIdx = it.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
            while (it.moveToNext() && remaining > 0) {
                val docId = it.getString(idIdx) ?: continue
                val name = it.getString(nameIdx).orEmpty()
                val mime = it.getString(mimeIdx).orEmpty()
                if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                    remaining = walk(treeUri, docId, depth + 1, remaining, out)
                    continue
                }
                if (!isAudioFile(name, mime)) continue
                val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                val track = readTrack(
                    uri = docUri,
                    name = name,
                    lastModifiedMs = if (it.isNull(modifiedIdx)) 0L else it.getLong(modifiedIdx),
                )
                if (track != null) {
                    out += track
                    remaining--
                }
            }
        }
        return remaining
    }

    private fun readTrack(uri: Uri, name: String, lastModifiedMs: Long): Track? = runCatching {
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            val title = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_TITLE)
            val artist = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ARTIST)
            val album = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_ALBUM)
            val durationMs = retriever
                .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull() ?: 0L
            Track(
                // Id sintético estable derivado de la URI del documento (positivo).
                id = (uri.toString().hashCode().toLong() and Long.MAX_VALUE).let {
                    if (it == 0L) 1L else it
                },
                title = LibraryCatalog.normalize(
                    title?.takeIf { it.isNotBlank() } ?: name.substringBeforeLast('.', name),
                    LibraryCatalog.FALLBACK_TITLE,
                ),
                artist = LibraryCatalog.normalize(artist, LibraryCatalog.FALLBACK_ARTIST),
                album = LibraryCatalog.normalize(album, LibraryCatalog.FALLBACK_ALBUM),
                albumId = 0L,
                artistId = 0L,
                durationMs = durationMs.coerceAtLeast(0L),
                trackNumber = 0,
                dateAddedSeconds = (lastModifiedMs.coerceAtLeast(0L) / 1000L),
                contentUri = uri.toString(),
                albumArtUri = null,
            )
        } finally {
            retriever.release()
        }
    }.getOrNull()

    private fun isAudioFile(name: String, mimeType: String): Boolean {
        if (mimeType.startsWith("audio/")) return true
        val extension = name.substringAfterLast('.', missingDelimiterValue = "").lowercase()
        return extension in AUDIO_EXTENSIONS
    }

    private companion object {
        val PROJECTION = arrayOf(
            DocumentsContract.Document.COLUMN_DOCUMENT_ID,
            DocumentsContract.Document.COLUMN_DISPLAY_NAME,
            DocumentsContract.Document.COLUMN_MIME_TYPE,
            DocumentsContract.Document.COLUMN_SIZE,
            DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        )

        /** Profundidad máxima de recursión dentro de cada árbol elegido. */
        const val MAX_DEPTH = 6

        /** Tope total de archivos de audio aceptados por escaneo. */
        const val MAX_FILES = 5_000

        val AUDIO_EXTENSIONS = setOf(
            "mp3", "m4a", "aac", "ogg", "oga", "opus", "flac", "wav", "webm",
        )
    }
}
