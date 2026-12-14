package com.auroramusic.app.domain.library

/**
 * Criterio de ordenación de la biblioteca (FASE 6-2.3.3).
 *
 * Modelo de dominio PURO (mismo criterio que `ThemeMode`): no importa Android
 * ni Compose, de modo que pueda probarse en una JVM normal.
 *
 * **Criterios admitidos** (los datos ya los proporciona `MediaStore` y el
 * modelo [Track]): título, artista, álbum, duración y fecha de incorporación.
 *
 * **`DATE_MODIFIED` excluido a propósito**: la consulta de MediaStore actual
 * no recupera esa columna y `Track` no la modela; incorporarla exige modificar
 * la consulta, fuera del alcance de esta fase (documentado en la auditoría
 * 6-2.3.2). Podrá añadirse como criterio cuando esa columna exista.
 *
 * - `storageValue` es estable: cambiarlo rompería las preferencias guardadas.
 * - `labelKey` es el identificador estable de la etiqueta visible, preparado
 *   para su futura localización (la UI lo mapeará a un recurso de cadena).
 * - No se persisten índices de menú ni posiciones de lista.
 */
enum class LibrarySortMode(
    val storageValue: String,
    val labelKey: String,
) {
    /** Título de la canción (predeterminado). */
    TITLE("title", "library_sort_title"),

    /** Nombre del artista. */
    ARTIST("artist", "library_sort_artist"),

    /** Nombre del álbum. */
    ALBUM("album", "library_sort_album"),

    /** Duración de la pista. */
    DURATION("duration", "library_sort_duration"),

    /** Fecha de incorporación al dispositivo. */
    DATE_ADDED("date_added", "library_sort_date_added");

    companion object {
        /**
         * Predeterminado: título. Reproduce exactamente la ordenación
         * histórica de la biblioteca (título ascendente).
         */
        val DEFAULT: LibrarySortMode = TITLE

        /**
         * Convierte el valor persistido en el criterio correspondiente.
         *
         * Cualquier valor desconocido, corrupto o ausente degrada de forma
         * segura a [DEFAULT] (mismo criterio que `ThemeMode.fromStorageValue`).
         */
        fun fromStorageValue(value: String?): LibrarySortMode = when (value) {
            "title" -> TITLE
            "artist" -> ARTIST
            "album" -> ALBUM
            "duration" -> DURATION
            "date_added" -> DATE_ADDED
            else -> DEFAULT
        }
    }
}

/**
 * Dirección de ordenación de la biblioteca (FASE 6-2.3.3).
 *
 * - `storageValue` estable (`asc`/`desc`); nunca índices.
 * - Valores desconocidos o ausentes degradan a [ASC], que reproduce el
 *   comportamiento histórico de la biblioteca.
 */
enum class LibrarySortDirection(val storageValue: String) {
    /** Ascendente (predeterminado). */
    ASC("asc"),

    /** Descendente. */
    DESC("desc");

    companion object {
        /** Predeterminado: ascendente (comportamiento histórico). */
        val DEFAULT: LibrarySortDirection = ASC

        /**
         * Convierte el valor persistido en la dirección correspondiente.
         * Cualquier valor desconocido, corrupto o ausente degrada a [DEFAULT].
         */
        fun fromStorageValue(value: String?): LibrarySortDirection = when (value) {
            "asc" -> ASC
            "desc" -> DESC
            else -> DEFAULT
        }
    }
}
