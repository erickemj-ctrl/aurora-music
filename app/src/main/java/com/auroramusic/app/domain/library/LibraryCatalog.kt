package com.auroramusic.app.domain.library

/**
 * Lógica pura de la biblioteca (FASE 3C): agrupaciones, búsqueda, ordenación
 * y formateo. **Sin dependencias de Android ni Compose**, para poder probarla
 * en una JVM normal.
 *
 * Se usa desde el repositorio (ordenación) y desde el ViewModel (agrupaciones
 * y búsqueda), evitando consultas redundantes a MediaStore: álbumes y artistas
 * se derivan de las canciones ya recuperadas.
 *
 * FASE 6-2.3.4: [sortTracks] acepta los criterios de [LibrarySortMode] y la
 * dirección de [LibrarySortDirection] (preferencias persistentes).
 */
object LibraryCatalog {

    // ── Valores de presentación cuando MediaStore no trae metadatos ─────────

    /** Título ausente o en blanco. */
    const val FALLBACK_TITLE = "Sin título"

    /** Artista ausente, en blanco o marcado por el sistema como desconocido. */
    const val FALLBACK_ARTIST = "Artista desconocido"

    /** Álbum ausente, en blanco o marcado por el sistema como desconocido. */
    const val FALLBACK_ALBUM = "Álbum desconocido"

    /** Marcadores que MediaStore/ID3 devuelven cuando no hay metadato. */
    private val UNKNOWN_MARKERS = setOf("", "<unknown>", "unknown", "null")

    /**
     * Normaliza un valor de metadato crudo: `null`, vacío o los marcadores de
     * «desconocido» de MediaStore devuelven [fallback]; el resto se devuelve
     * tal cual (sin alterar los datos originales más allá de lo necesario).
     */
    fun normalize(raw: String?, fallback: String): String {
        val trimmed = raw?.trim().orEmpty()
        return if (trimmed.isEmpty() || trimmed.lowercase() in UNKNOWN_MARKERS) {
            fallback
        } else {
            trimmed
        }
    }

    // ── Agrupaciones ────────────────────────────────────────────────────────

    /**
     * Clave de agrupación de álbum: usa `ALBUM_ID` cuando existe y, si no
     * (IDs ausentes), agrupa por nombre para no fragmentar el mismo álbum.
     */
    private fun albumKey(track: Track): String =
        if (track.albumId > 0L) "id:${track.albumId}" else "name:${track.album}"

    /** Clave de agrupación de artista (misma lógica que [albumKey]). */
    private fun artistKey(track: Track): String =
        if (track.artistId > 0L) "id:${track.artistId}" else "name:${track.artist}"

    /**
     * Agrupa las canciones en álbumes: recuento, artista representativo
     * (el del primer track del grupo) y primera carátula disponible.
     * Orden: por nombre insensible a mayúsculas.
     *
     * No duplica canciones: cada canción pertenece exactamente a un álbum.
     */
    fun groupAlbums(tracks: List<Track>): List<Album> =
        tracks.groupBy(::albumKey).map { (_, group) ->
            Album(
                id = group.first().albumId,
                name = group.first().album,
                artist = group.first().artist,
                trackCount = group.size,
                albumArtUri = group.firstNotNullOfOrNull { it.albumArtUri },
            )
        }.sortedBy { it.name.lowercase() }

    /**
     * Agrupa las canciones en artistas con recuento de canciones y de
     * álbumes **distintos**. Orden: por nombre insensible a mayúsculas.
     */
    fun groupArtists(tracks: List<Track>): List<Artist> =
        tracks.groupBy(::artistKey).map { (_, group) ->
            Artist(
                id = group.first().artistId,
                name = group.first().artist,
                trackCount = group.size,
                albumCount = group.map(::albumKey).distinct().size,
            )
        }.sortedBy { it.name.lowercase() }

    // ── Búsqueda y ordenación ───────────────────────────────────────────────

    /**
     * Búsqueda local **insensible a mayúsculas** sobre título, artista y
     * álbum. Consulta vacía o en blanco → todas las canciones (sin filtrar).
     * Sin red ni consultas: filtra la lista ya recuperada.
     */
    fun search(tracks: List<Track>, query: String): List<Track> {
        val needle = query.trim()
        if (needle.isEmpty()) return tracks
        val needleLower = needle.lowercase()
        return tracks.filter { track ->
            track.title.lowercase().contains(needleLower) ||
                track.artist.lowercase().contains(needleLower) ||
                track.album.lowercase().contains(needleLower)
        }
    }

    /**
     * Ordenación de canciones (FASE 6-2.3.4) — **definición única del criterio**
     * (fuente de verdad en memoria; la proyección SQL de `MediaStoreAudioDataSource`
     * la replica como pre-orden, pero este comparador garantiza el orden final).
     *
     * - Cadenas: insensibles a mayúsculas; vacías o ausentes ordenan sin error.
     * - Duración y fecha: comparación **numérica** (`durationMs`,
     *   `dateAddedSeconds`), nunca como texto.
     * - Desempate determinista en todos los criterios (título y, al final,
     *   `id`) para que ninguna canción cambie arbitrariamente de posición.
     * - `DESC` invierte la cadena completa de comparación (coherente y
     *   determinista).
     * - Sin cambios de criterio: `TITLE + ASC` reproduce exactamente la
     *   ordenación histórica de la biblioteca.
     */
    fun sortTracks(
        tracks: List<Track>,
        mode: LibrarySortMode = LibrarySortMode.DEFAULT,
        direction: LibrarySortDirection = LibrarySortDirection.DEFAULT,
    ): List<Track> {
        val comparator = when (mode) {
            LibrarySortMode.TITLE ->
                compareBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.title }
                    .thenBy { it.id }

            LibrarySortMode.ARTIST ->
                compareBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.artist }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                    .thenBy { it.id }

            LibrarySortMode.ALBUM ->
                compareBy(String.CASE_INSENSITIVE_ORDER) { track: Track -> track.album }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                    .thenBy { it.id }

            LibrarySortMode.DURATION ->
                compareBy<Track> { it.durationMs }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                    .thenBy { it.id }

            LibrarySortMode.DATE_ADDED ->
                compareBy<Track> { it.dateAddedSeconds }
                    .thenBy(String.CASE_INSENSITIVE_ORDER) { it.title }
                    .thenBy { it.id }
        }
        val ordered = if (direction == LibrarySortDirection.DESC) comparator.reversed() else comparator
        return tracks.sortedWith(ordered)
    }

    // ── Formateo ────────────────────────────────────────────────────────────

    /**
     * Duración legible: `m:ss` por debajo de una hora, `h:mm:ss` por encima.
     * Valores negativos o cero → `0:00`.
     */
    fun formatDuration(durationMs: Long): String {
        val totalSeconds = (durationMs.coerceAtLeast(0L)) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            "%d:%02d:%02d".format(hours, minutes, seconds)
        } else {
            "%d:%02d".format(minutes, seconds)
        }
    }
}
