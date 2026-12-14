package com.auroramusic.app.domain.library

/**
 * Álbum derivado de las canciones reales (FASE 3C).
 *
 * Se agrupa en memoria a partir de [Track] (ver [LibraryCatalog.groupAlbums])
 * para no realizar consultas redundantes a MediaStore.
 *
 * @param id `ALBUM_ID` del grupo, o un valor sintético negativo cuando los
 *   archivos no declaran álbum (IDs ausentes).
 * @param name nombre normalizado (nunca vacío; «Álbum desconocido» si falta).
 * @param artist artista del primer álbum representativo del grupo.
 * @param trackCount número de canciones del grupo.
 * @param albumArtUri primera carátula disponible del grupo, o `null`.
 */
data class Album(
    val id: Long,
    val name: String,
    val artist: String,
    val trackCount: Int,
    val albumArtUri: String?,
)
