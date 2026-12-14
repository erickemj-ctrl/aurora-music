package com.auroramusic.app.domain.library

/**
 * Artista derivado de las canciones reales (FASE 3C).
 *
 * Se agrupa en memoria a partir de [Track] (ver [LibraryCatalog.groupArtists])
 * para no realizar consultas redundantes a MediaStore.
 *
 * @param id `ARTIST_ID` del grupo, o un valor sintético negativo cuando los
 *   archivos no declaran artista (IDs ausentes).
 * @param name nombre normalizado (nunca vacío; «Artista desconocido» si falta).
 * @param trackCount número de canciones del artista.
 * @param albumCount número de álbumes **distintos** del artista.
 */
data class Artist(
    val id: Long,
    val name: String,
    val trackCount: Int,
    val albumCount: Int,
)
