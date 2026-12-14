package com.auroramusic.app.domain.library

/**
 * Canción de la biblioteca local (FASE 3C).
 *
 * Modelo de dominio PURO: sin dependencias de Android ni Compose, de modo que
 * pueda probarse en una JVM normal. Los valores provienen de MediaStore
 * (`MediaStore.Audio.Media`) y se mantienen **tal cual**; el maquillaje de
 * presentación (título ausente, artista desconocido…) lo hace
 * [com.auroramusic.app.data.library.AudioRowMapper] antes de construir este
 * modelo, sin alterar los datos originales del dispositivo.
 *
 * @param id `_ID` de MediaStore (identificador de fila, no de canción lógica).
 * @param title título normalizado para mostrar (nunca vacío).
 * @param artist intérprete normalizado para mostrar (nunca vacío).
 * @param album álbum normalizado para mostrar (nunca vacío).
 * @param albumId `ALBUM_ID` (puede ser 0 cuando el archivo no lo declara).
 * @param artistId `ARTIST_ID` (puede ser 0 cuando el archivo no lo declara).
 * @param durationMs duración en milisegundos (`DURATION`).
 * @param trackNumber número de pista (`TRACK`); 0 si no está declarado.
 * @param dateAddedSeconds fecha de incorporación en **segundos** (`DATE_ADDED`,
 *   MediaStore almacena segundos desde la época, no milisegundos).
 * @param contentUri URI `content://` del archivo (nunca una ruta física).
 * @param albumArtUri URI `content://` de la carátula del álbum, o `null` si no
 *   hay álbum id válido (la imagen puede seguir sin existir: ver limitaciones).
 */
data class Track(
    val id: Long,
    val title: String,
    val artist: String,
    val album: String,
    val albumId: Long,
    val artistId: Long,
    val durationMs: Long,
    val trackNumber: Int,
    val dateAddedSeconds: Long,
    val contentUri: String,
    val albumArtUri: String?,
)
