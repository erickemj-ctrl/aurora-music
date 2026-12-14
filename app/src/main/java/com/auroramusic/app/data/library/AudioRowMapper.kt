package com.auroramusic.app.data.library

import com.auroramusic.app.domain.library.LibraryCatalog
import com.auroramusic.app.domain.library.Track

/**
 * Mapea una fila cruda de MediaStore a un [Track] de dominio (FASE 3C).
 *
 * Objeto puro (sin Android): las URIs `content://` las calcula
 * [MediaStoreAudioDataSource] y se pasan como parámetro, de modo que todo el
 * mapeo sea testeable en JVM.
 *
 * Reglas:
 * - Los metadatos ausentes, en blanco o marcados como desconocidos por el
 *   sistema (`<unknown>`) se sustituyen por valores de presentación de
 *   [LibraryCatalog] **sin tocar el resto de datos**.
 * - Los IDs pueden ser 0 (archivo sin álbum/artista declarados).
 * - La duración, el número de pista y la fecha se conservan tal cual.
 */
object AudioRowMapper {

    /**
     * @param contentUri URI `content://` de la canción (obligatoria).
     * @param albumArtUri URI de carátula o `null` cuando `albumId` no existe.
     */
    fun toTrack(row: AudioRow, contentUri: String, albumArtUri: String?): Track =
        Track(
            id = row.id,
            title = LibraryCatalog.normalize(row.title, LibraryCatalog.FALLBACK_TITLE),
            artist = LibraryCatalog.normalize(row.artist, LibraryCatalog.FALLBACK_ARTIST),
            album = LibraryCatalog.normalize(row.album, LibraryCatalog.FALLBACK_ALBUM),
            albumId = row.albumId.coerceAtLeast(0L),
            artistId = row.artistId.coerceAtLeast(0L),
            durationMs = row.durationMs.coerceAtLeast(0L),
            trackNumber = row.trackNumber.coerceIn(0, 999),
            dateAddedSeconds = row.dateAddedSeconds.coerceAtLeast(0L),
            contentUri = contentUri,
            albumArtUri = albumArtUri,
        )
}
