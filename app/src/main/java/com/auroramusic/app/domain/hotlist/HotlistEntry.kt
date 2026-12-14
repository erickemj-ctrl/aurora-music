package com.auroramusic.app.domain.hotlist

/**
 * Entrada de la Hotlist (selección personal del usuario; Etapa F).
 *
 * Cada aparición es una entrada independiente: dos entradas pueden apuntar a
 * la misma canción y son distinguibles por [entryId]. La canción se
 * referencia por su identificador estable del catálogo local ([trackId],
 * `Track.id` de MediaStore); los metadatos visuales (título, artista,
 * portada) **no** se guardan aquí — se resuelven contra el catálogo actual,
 * de modo que nunca quedan obsoletos ni se convierten en una segunda fuente
 * de verdad.
 *
 * Es una estructura independiente de la cola de reproducción: no reutiliza
 * `QueueEntry` ni su identidad (`entryId` de cola), porque Hotlist y cola
 * son colecciones distintas con ciclos de vida distintos.
 *
 * @param entryId identificador único y estable de **esta aparición**,
 *   generado al añadirla y conservado en persistencia.
 * @param trackId identificador estable de la canción en el catálogo local.
 */
data class HotlistEntry(
    val entryId: String,
    val trackId: Long,
)
