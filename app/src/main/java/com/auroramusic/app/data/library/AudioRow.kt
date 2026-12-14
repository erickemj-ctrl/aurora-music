package com.auroramusic.app.data.library

/**
 * Fila cruda de MediaStore **antes** de aplicar valores de presentación
 * (FASE 3C). Tipo puro (sin Android) para poder probar el mapeo en JVM.
 *
 * Los campos son anulables porque MediaStore no garantiza metadatos:
 * un archivo puede no tener título, artista ni álbum.
 */
data class AudioRow(
    val id: Long,
    val title: String?,
    val artist: String?,
    val album: String?,
    val albumId: Long,
    val artistId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val dateAddedSeconds: Long,
    val mimeType: String?,
)
